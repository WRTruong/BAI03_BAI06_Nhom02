# Phân công BT03 – Hệ thống phòng chat nhiều phòng (Nhóm 02)

Mã nhóm 02, lớp 23DTHE4. Cổng TCP 7002, UDP 8002. Dòng chào `[G02] ChatServer`.
Giao thức: văn bản, mỗi lệnh một dòng, UTF-8 (`BufferedReader` / `PrintWriter`).

## 1. Kiến trúc và giao thức

- Server: 1 tiến trình. Tuyến chính `accept()`. Mỗi client có 1 tuyến `ClientHandler`.
- Client: 1 tiến trình. Tuyến chính đọc bàn phím và gửi lệnh. Tuyến phụ `ServerListener` nhận và in tin.
- Dùng chung trên server: `Map<phòng, Room>` (`ConcurrentHashMap`). Trong mỗi phòng: tập thành viên, lịch sử 10 tin gần nhất, `Semaphore` giới hạn 10 người.
- Log: thời gian, tên tuyến (`Thread.currentThread().getName()`), IP, tên máy, cổng client.

| Lệnh | Hướng | Phản hồi |
|---|---|---|
| `/nick <tên>` | Client → Server | `OK` hoặc `ERR tên đã tồn tại` |
| `/rooms` | Client → Server | `ROOMS <phòng>(<số>) ...` |
| `/join <phòng>` | Client → Server | `OK` + thông báo cho phòng |
| `/leave` | Client → Server | `OK`, xóa phòng nếu trống |
| `/who` | Client → Server | danh sách thành viên trong phòng |
| `/whois <tên>` | Client → Server | IP, tên máy, cổng (lấy từ `Socket`/`InetAddress`) |
| `/pm <tên> <nội dung>` | Client → Server | gửi riêng (nâng cao) |
| `/quit` | Client → Server | `BYE` |
| `<nội dung>` | Client → Server | `[phòng] tên: nội dung` gửi mọi thành viên |
| `/auto <n>` | Client (cục bộ) | gửi n tin liên tiếp, cách 50 ms |

## 2. Phân công

| Thành viên | Vai trò | Module / lớp phụ trách | Tỉ lệ |
|---|---|---|---|
| Nguyễn Văn Trưởng | Nhóm trưởng | `AppConfig`, `Protocol`, `ChatServer` (accept, đặt tên tuyến), `ClientHandler` (điều phối lệnh, `/nick`, `/join`, `/leave`, `/rooms`, `/who`, `/whois`, `/pm`, thông báo mất kết nối), UDP broadcast `WHERE_IS_CHAT_G02`, tích hợp, báo cáo, demo | 26% |
| Nguyễn Đình Hòa | Thành viên | `ChatClient`: tuyến bàn phím, tuyến `ServerListener`, `/nick`, `/auto <n>`, hiển thị tin nhắn, thông báo mất kết nối, kết nối lại | 26% |
| Nguyễn Ngọc Đông Nghi | Thành viên | `RoomManager`, `Room`: tạo/xóa phòng, thêm/xóa thành viên, gửi tin an toàn, lịch sử 10 tin gần nhất, giới hạn 10 người/phòng bằng `Semaphore`, kiểm tra trùng tên | 26% |
| Hồ Thúy Phượng | Thành viên | `ChatLogger` (log ra console + `logs/server.log`, có thời gian, tên tuyến, IP/tên máy/cổng client), mục 1.1 bảng kịch bản demo, mục 1.2 trả lời 6 câu hỏi, soát báo cáo | 22% |

Tổng: 100%.

## 3. Giao diện giữa các module (thống nhất trước khi code)

- `RoomManager.listRooms()` → `ROOMS lop(3) ...`
- `RoomManager.join(Room, nick, ClientHandler)` → `boolean` (false nếu phòng đủ 10 người)
- `Room.broadcast(String line)` → gửi cho mọi thành viên, không lỗi khi vừa gửi vừa thêm/xóa
- `Room.addHistory(line)`, `Room.snapshotHistory()` → tối đa 10 dòng cuối
- `ClientHandler.send(String line)` → gửi 1 dòng cho client
- `ChatLogger.log(Socket, String)` → ghi 1 dòng log

## 4. Mốc thời gian

1. Bước 1 (Trưởng + Nghi): server chạy được, nhiều client kết nối qua ZeroTier, `/nick`, `/join`, `/rooms`, gửi tin trong phòng.
2. Bước 2 (Hòa): client hoàn chỉnh, `/auto 20` trong phòng "lop", 2 máy khác mạng server nhận đủ tin.
3. Bước 3 (Phượng): log đầy đủ, kiểm tra IP 2 client khác mạng server; ghi bảng 1.1, trả lời 1.2.
4. Bước 4 (cả nhóm): nâng cao `/pm`, lịch sử 10 tin, giới hạn 10 người, UDP broadcast tìm server.
5. Bước 5 (cả nhóm): chạy kịch bản demo 6 bước, quay video, nộp báo cáo.

## 5. Kịch bản demo cần chuẩn bị (theo đề)

1. Mỗi máy chạy `ipconfig`, ping/tracert tới server qua ZeroTier.
2. Server in `[G02] ChatServer`; mỗi thành viên chạy client, `/nick`, `/join lop`; một người `/join` phòng khác rồi `/rooms`.
3. `/whois <tên>` người ở máy khác mạng: hiện IP, tên máy, cổng.
4. Cả nhóm chạy `/auto 20` trong phòng "lop": mỗi máy nhận đúng 20 × (số client − 1) tin, đúng thứ tự từng người.
5. Một người ngắt mạng (tắt 4G/VPN) hoặc đóng client đột ngột: server không dừng, phòng được cập nhật.
6. `SAFE_MODE = false`: chạy `/auto` và một người liên tục `/join`, `/leave`.

## 6. Việc cần làm ngay

- [ ] Trưởng: hoàn thiện `ClientHandler` và kiểm tra kết nối ZeroTier giữa các máy.
- [ ] Nghi: hoàn thiện `Room`, `RoomManager`.
- [ ] Hòa: hoàn thiện `ChatClient` (giao diện console, `/auto`).
- [ ] Phượng: hoàn thiện `ChatLogger`, chuẩn bị mẫu báo cáo 1.1 và 1.2.
