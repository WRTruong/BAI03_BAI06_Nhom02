# Báo cáo BT03 - Hệ thống phòng chat nhiều phòng (Nhóm 02)

## 1.1 Bảng kịch bản demo

| Bước | Thao tác | Kết quả cần chứng minh |
|---|---|---|
| 0 | Mỗi máy chạy `ipconfig`/`ifconfig`; client chạy `ping`/`tracert` tới server | IP máy S và ít nhất 2 máy client thuộc mạng khác nhau; ping/tracert thành công qua VPN/Internet |
| 1 | Máy S chạy server; mỗi thành viên chạy client trên máy mình, đặt tên, vào cùng phòng | Dòng chào `[G02] ChatServer`; tin tiếng Việt hiển thị đúng trên mọi máy |
| 2 | Một thành viên `/join` sang phòng khác, gõ `/rooms` | Phòng giảm thành viên; phòng trống bị xóa |
| 3 | Gõ `/whois <tên một thành viên ở mạng khác>` | Hiện IP (thuộc mạng khác máy S hoặc IP VPN), tên máy, cổng lấy từ `Socket`/`InetAddress` |
| 4 | Các thành viên cùng gõ `/auto 20` trong phòng `lop` | Mỗi máy báo nhận đủ số tin, đúng thứ tự từng người; log server có tên tuyến |
| 5 | Một thành viên ngắt mạng (tắt 4G/VPN) hoặc đóng client đột ngột | Server phát hiện, xóa khỏi phòng, thông báo cho phòng; server không dừng |
| 6 | `SAFE_MODE = false`; các máy chạy `/auto`, một thành viên liên tục `/join`, `/leave` | Có thể xuất hiện race (thiếu tin hoặc lỗi đồng bộ) |

## 1.2 Trả lời 6 câu hỏi

1. Khi client thoát đột ngột, server phát hiện bằng dấu hiệu nào? Nếu không xóa client khỏi phòng thì việc gửi tin bị ảnh hưởng thế nào?
   - Phát hiện qua `readLine()` trả `null` hoặc ném `IOException` khi socket đóng.
   - Nếu không xóa, `broadcast` vẫn gửi tin cho socket đã đóng, gây lỗi/bỏ tin và danh sách thành viên sai.

2. Vì sao thao tác duyệt danh sách thành viên để gửi tin phải đồng bộ với thao tác vào/rời phòng? Nhóm dùng cấu trúc dữ liệu gì?
   - Để tránh `ConcurrentModificationException` và gửi tin cho client đã rời phòng.
   - Dùng `ConcurrentHashMap` cho tập thành viên, snapshot danh sách trước khi gửi.

3. Hai người gửi tin vào cùng phòng đồng thời: các tin có thể bị trộn ký tự hoặc sai thứ tự không? Vì sao?
   - Mỗi tin là một dòng UTF-8 gửi qua TCP; không bị trộn ký tự trong một dòng.
   - Giữa các client, thứ tự nhận có thể xen kẽ, nhưng mỗi người gửi vẫn giữ đúng thứ tự tin của mình.

4. Vì sao client cần 2 tuyến? Nếu chỉ có 1 tuyến thì người dùng sẽ thấy gì?
   - Tuyến chính đọc bàn phím và gửi; tuyến phụ nhận và in tin.
   - Nếu chỉ 1 tuyến, khi đang chờ nhận tin thì không nhập được lệnh (hoặc ngược lại).

5. Vì sao chọn mô hình mỗi client một tuyến mà không dùng thread pool 4 tuyến cho ứng dụng chat?
   - Server không biết trước số client; tạo tuyến theo nhu cầu đơn giản và mỗi client độc lập.
   - Pool cố định có thể hết tuyến khi nhiều client cùng kết nối.

6. Nếu không chỉ định UTF-8 cho Reader/Writer, khi chạy server trên Windows và client trên Linux thì điều gì có thể xảy ra?
   - Dùng charset mặc định của từng hệ điều hành; tiếng Việt có thể hiển thị sai (mojibake).
