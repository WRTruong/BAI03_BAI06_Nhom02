# BÁO CÁO BÀI TẬP NHÓM BT03
## Hệ thống phòng chat nhiều phòng – Nhóm 02

- **Lớp:** 23DTHE4
- **Mã nhóm:** 02
- **Cổng TCP:** 7002
- **Cổng UDP:** 8002
- **Dòng chào:** `[G02] ChatServer`
- **Ngôn ngữ:** Java (console)
- **Thành viên:**
  - Nguyễn Văn Trưởng (nhóm trưởng)
  - Nguyễn Đình Hòa
  - Nguyễn Ngọc Đông Nghi
  - Hồ Thúy Phượng

---

## 1.1. Bảng kịch bản demo

| Bước | Thao tác | Kết quả cần chỉ ra | Minh chứng |
|---|---|---|---|
| 0 | Mỗi máy chạy `ipconfig`/`ifconfig`; trên các máy client chạy `ping`/`tracert` tới Server | IP máy S và ít nhất 2 máy client thuộc mạng khác nhau; ping/tracert tới Server thành công qua VPN/Internet | `[DÁN ẢNH ipconfig máy S]` `[DÁN ẢNH ipconfig client 1]` `[DÁN ẢNH ipconfig client 2]` `[DÁN ẢNH ping/tracert]` |
| 1 | Máy S chạy Server; mỗi thành viên chạy Client trên máy mình, đặt tên, vào cùng phòng | Tin nhắn tiếng Việt hiển thị đúng trên mọi máy; server in `[G02] ChatServer` | `[DÁN ẢNH console server có banner]` `[DÁN ẢNH console client có tin tiếng Việt]` `[DÁN ẢNH logs/server.log]` |
| 2 | Một thành viên `/join` sang phòng khác, gõ `/rooms` | Phòng cũ giảm thành viên; phòng trống bị xóa | `[DÁN ẢNH /rooms trước]` `[DÁN ẢNH /rooms sau]` `[DÁN ẢNH log xóa phòng]` |
| 3 | Gõ `/whois <tên một thành viên ở mạng khác>` | Hiện IP (thuộc mạng khác máy S hoặc IP VPN), tên máy, cổng – lấy từ `Socket`/`InetAddress` | `[DÁN ẢNH kết quả /whois]` |
| 4 | Các thành viên cùng gõ `/auto 20` trong phòng `lop` | Mỗi máy báo nhận đủ số tin, đúng thứ tự từng người; log server có tên tuyến | `[DÁN ẢNH đếm tin trên từng client]` `[DÁN ẢNH log server có ClientHandler-1/2/3]` |
| 5 | Một thành viên ngắt mạng (tắt 4G/VPN) hoặc đóng đột ngột Client | Server phát hiện, xóa khỏi phòng, thông báo cho phòng; server không dừng | `[DÁN ẢNH log server dòng mất kết nối]` `[DÁN ẢNH thông báo trên client khác]` |
| 6 | `SAFE_MODE = false`; các máy chạy `/auto`, một thành viên liên tục `/join`, `/leave` | Xuất hiện `ConcurrentModificationException` hoặc thiếu tin nhắn | `[DÁN ẢNH log lỗi/thiếu tin]` |

---

## 1.2. Trả lời câu hỏi gợi ý

### Câu 1. Khi client thoát đột ngột, server phát hiện bằng dấu hiệu nào? Nếu không xóa client đó khỏi phòng thì việc gửi tin bị ảnh hưởng gì?

Server phát hiện qua `in.readLine()` trong `ClientHandler.run()` trả về `null` (EOF – client đóng socket) hoặc ném `IOException` (ví dụ `SocketException: Connection reset` khi client mất mạng đột ngột). Khối `finally` của `ClientHandler` sẽ chạy: đóng socket, gọi `RoomManager.leave(...)` để xóa client khỏi phòng, và `Room.broadcast(...)` thông báo cho các thành viên còn lại.

Nếu **không** xóa client đó khỏi phòng, khi một thành viên khác gửi tin, `Room.broadcast()` sẽ cố `PrintWriter.println()` vào socket đã đóng của client kia → ném `IOException`. Tùy cách xử lý, việc này có thể làm tuyến gửi tin dừng giữa chừng (các thành viên phía sau không nhận được tin), hoặc log đầy lỗi. Ngoài ra `/who` và `/rooms` sẽ hiển thị sai số thành viên, và phòng có thể không bao giờ bị xóa dù đã trống.

### Câu 2. Vì sao thao tác duyệt danh sách thành viên để gửi tin phải được đồng bộ với thao tác vào/rời phòng? Nhóm dùng cấu trúc dữ liệu gì?

`ConcurrentHashMap` chỉ đảm bảo an toàn cho **một thao tác đơn lẻ** (`put`, `remove`, `get`). Khi **duyệt** tập thành viên (`for (ClientHandler h : members.values())`) để gửi tin, nếu tuyến khác đang `put`/`remove` (do có người `/join` hoặc `/leave`), việc duyệt có thể:

- Với `HashMap` thường: ném `ConcurrentModificationException`.
- Với `ConcurrentHashMap`: không ném exception, nhưng có thể **bỏ sót** thành viên vừa thêm hoặc **gửi thừa** cho thành viên vừa rời, dẫn đến thiếu/thừa tin.

Nhóm dùng `ConcurrentHashMap<String, ClientHandler>` cho `Room.members`, và **đồng bộ khi duyệt gửi tin** bằng cách `synchronized` trên `Room` (hoặc copy snapshot danh sách thành viên ra một `List` rồi gửi ngoài khóa). Cách này đảm bảo: tại thời điểm gửi, danh sách thành viên là nhất quán; thao tác vào/rời phòng phải chờ khóa, không chen ngang giữa lúc đang gửi.

### Câu 3. Hai người gửi tin vào cùng phòng đúng cùng lúc: các tin có thể bị trộn lẫn ký tự hoặc đến sai thứ tự không? Vì sao?

Về **trộn ký tự**: nếu hai tuyến `ClientHandler` khác nhau cùng gọi `send()` trên **cùng một** `ClientHandler` đích, `PrintWriter.println()` không phải thao tác nguyên tử trên toàn bộ dòng → hai dòng có thể bị xen kẽ ký tự. Nhóm tránh bằng cách `synchronized` trên method `send()` của `ClientHandler` (hoặc trên `Room` khi broadcast), đảm bảo mỗi lần ghi một dòng là trọn vẹn.

Về **thứ tự**: thứ tự tin giữa hai người gửi khác nhau phụ thuộc thời điểm server nhận được dòng từ mỗi socket – không có thứ tự toàn cục cố định. Tuy nhiên **thứ tự từng người gửi** phải đúng: mỗi `ClientHandler` xử lý tuần tự từng dòng `readLine()` của một client, nên các tin của cùng một người đến server và được broadcast theo đúng thứ tự họ gõ. Đây là điều kiện đủ cho yêu cầu `/auto 20` (mỗi máy nhận đủ 20 tin của từng người, đúng thứ tự từng người).

### Câu 4. Vì sao client cần 2 tuyến? Nếu chỉ có một tuyến thì người dùng sẽ thấy gì?

Client cần 2 tuyến:
- **Tuyến chính:** đọc bàn phím (`System.in`) và gửi lệnh/tin lên server.
- **Tuyến phụ (`ServerListener`):** đọc từ socket và in tin nhắn đến từ server.

Nếu chỉ có 1 tuyến, client sẽ bị **chặn** ở `keyboard.readLine()` (chờ người dùng gõ Enter). Trong lúc đó, tin nhắn từ người khác gửi đến vẫn nằm trong buffer của socket nhưng không được đọc → người dùng **không thấy tin mới** cho tới khi họ gõ một dòng gì đó. Cảm giác như ứng dụng "treo", không nhận tin, không cập nhật danh sách phòng. Vì vậy phải tách tuyến nhận ra tuyến riêng, chạy song song với tuyến bàn phím.

### Câu 5. Vì sao chọn mô hình mỗi client một tuyến mà không dùng thread pool 4 tuyến cho ứng dụng chat?

Mỗi kết nối chat là **blocking I/O kéo dài suốt phiên**: tuyến `ClientHandler` bị chặn ở `in.readLine()` cho tới khi client gửi dòng tiếp theo hoặc ngắt kết nối. Nếu dùng thread pool 4 tuyến, chỉ phục vụ được **tối đa 4 client đồng thời**; client thứ 5 phải chờ một tuyến rảnh – mà tuyến chỉ rảnh khi client cũ thoát. Với ứng dụng chat nhiều người, điều này không chấp nhận được.

Mô hình **mỗi client một tuyến** cho phép phục vụ đồng thời nhiều client (giới hạn bởi tài nguyên máy), đơn giản, dễ hiểu, phù hợp bài tập và yêu cầu R1. Thread pool phù hợp khi tác vụ **ngắn** (xử lý xong trong vài ms rồi trả tuyến về pool), không phù hợp với kết nối dài hạn như chat.

### Câu 6. Nếu không chỉ định UTF-8 cho Reader/Writer, khi chạy server trên Windows và client trên Linux thì điều gì có thể xảy ra?

`InputStreamReader` / `OutputStreamWriter` mặc định dùng **charset mặc định của JVM** – không phải UTF-8. Trên Windows (với locale Việt Nam) thường là `windows-1252` hoặc `CP1258`; trên Linux thường là `UTF-8`. Khi server Windows ghi tiếng Việt có dấu bằng charset Windows, client Linux đọc bằng UTF-8 → **mojibake** (ký tự lỗi như `Ã©`, `Æ°`, `â€œ`), hoặc mất ký tự có dấu; chiều ngược lại cũng vậy. Vì vậy phải chỉ định `StandardCharsets.UTF_8` cho cả `BufferedReader` và `PrintWriter` ở **cả hai phía** (server và client), như nhóm đã làm trong `AppConfig.CHARSET`.

---

## 2. Phân công (trích từ `docs/PHANCONG.md`)

| Thành viên | Vai trò | Module / lớp phụ trách | Tỉ lệ |
|---|---|---|---|
| Nguyễn Văn Trưởng | Nhóm trưởng | `AppConfig`, `Protocol`, `ChatServer`, `ClientHandler`, UDP broadcast, tích hợp, báo cáo, demo | 26% |
| Nguyễn Đình Hòa | Thành viên | `ChatClient`: tuyến bàn phím, tuyến `ServerListener`, `/nick`, `/auto`, hiển thị, kết nối lại | 26% |
| Nguyễn Ngọc Đông Nghi | Thành viên | `RoomManager`, `Room`: tạo/xóa phòng, thêm/xóa thành viên, gửi tin an toàn, lịch sử 10 tin, giới hạn 10 người | 26% |
| Hồ Thúy Phượng | Thành viên | `ChatLogger`, mục 1.1, mục 1.2, soát báo cáo | 22% |

---

## 3. Ghi chú kỹ thuật

- `ChatLogger` dùng `BufferedWriter` mở một lần, `synchronized` trên cả `log(...)` và `close()`, đảm bảo an toàn khi nhiều tuyến `ClientHandler` cùng ghi log.
- `getHostName()` được bọc `try/catch`, fallback về IP nếu reverse DNS chậm – tránh treo khi demo qua ZeroTier/4G.
- Log ghi ra cả console và `logs/server.log`, định dạng: `thời gian | tên tuyến | IP (tên máy):cổng | sự kiện`.
- `SAFE_MODE` đọc từ `-Dsafe.mode=false`; mặc định `true`. Khi `false`, tắt đồng bộ để tái hiện lỗi khi demo (bước 6).
