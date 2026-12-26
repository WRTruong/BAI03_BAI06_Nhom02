# BT03 - Hệ thống phòng chat nhiều phòng (Nhóm 02)

Cổng TCP 7002, cổng UDP 8002, dòng chào `[G02] ChatServer`. Java thuần, không dùng thư viện ngoài.

## Cấu trúc

```
src/chat/common/AppConfig.java      Hằng số chung (cổng, banner, giới hạn phòng, SAFE_MODE)
src/chat/common/Protocol.java       Hằng số lệnh: /nick, /rooms, /join, /leave, /who, /whois, /pm, /quit
src/chat/server/ChatServer.java     main server, vòng lặp accept
src/chat/server/UdpDiscovery.java   tuyến UDP trả lời WHERE_IS_CHAT_G02
src/chat/server/ClientHandler.java  tuyến phục vụ 1 client
src/chat/server/RoomManager.java    quản lý phòng dùng chung
src/chat/server/Room.java           phòng: thành viên, lịch sử tin, gửi tin
src/chat/server/ChatLogger.java     ghi log (thời gian, tên tuyến, IP/tên máy/cổng client)
src/chat/client/ChatClient.java     client console: tuyến bàn phím + tuyến nhận tin
docs/PHANCONG.md                    phân công theo thành viên
```

## Biên dịch và chạy (Windows)

```
build.bat
run-server.bat
run-client.bat <địa-chỉ-server> [cổng]
```

Ví dụ: `run-client.bat may-nhan` (dùng mặc định cổng 7002).
Tìm server bằng UDP broadcast: gửi `WHERE_IS_CHAT_G02` tới cổng UDP 8002, server trả lời `HERE_IS_CHAT_G02 7002`.
Chạy không an toàn để demo: `java -Dsafe.mode=false -cp out chat.server.ChatServer`.
