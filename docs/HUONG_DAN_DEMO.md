# Huong dan chay demo BT03 (3 may ZeroTier)

## Chuan bi
- May S: chay server.
- May A, may B: chay client.
- Ghi IP ZeroTier cua 3 may (vi du: S=10.x.x.1, A=10.x.x.2, B=10.x.x.3).
- Mo cong TCP 7002 va UDP 8002 tren may S neu firewall chan.

## Mo cong (firewall) tren may S
- Lam tren may chay server (may S), mo PowerShell voi quyen Administrator va chay:
```powershell
New-NetFirewallRule -DisplayName "Chat TCP 7002" -Direction Inbound -Protocol TCP -LocalPort 7002 -Action Allow
New-NetFirewallRule -DisplayName "Chat UDP 8002" -Direction Inbound -Protocol UDP -LocalPort 8002 -Action Allow
```
- Hoac qua giao dien:
  1. Mo Windows Defender Firewall.
  2. Chon Advanced settings.
  3. Chon Inbound Rules -> New Rule.
  4. Chon Port -> TCP -> 7002 -> Allow -> Next -> dat ten.
  5. Lap lai cho UDP 8002.
- Kiem tra tu may client: `Test-NetConnection <IP_ZT_SERVER> -Port 7002`. Neu `TcpTestSucceeded : True` la thanh cong.

## Buoc 0 - Kiem tra mang
- Tren may S: `ipconfig` (Windows) hoac `ifconfig` (Linux). Ghi IP ZeroTier.
- Tren may A va B: `ipconfig`/`ifconfig`.
- Tren may A va B: `ping <IP_ZT_S>` va `tracert <IP_ZT_S>` (Windows) hoac `traceroute`.
- Ket qua can chi ra: IP may S va it nhat 2 may client thuoc mang khac nhau; ping/tracert thanh cong qua VPN/Internet.

## Buoc 1 - Chay server va client, vao cung phong
- May S: `java -cp out chat.server.ChatServer`
- Ket qua: in `[G02] ChatServer`, TCP port 7002, UDP port 8002, SAFE_MODE=true.
- May A: `java -cp out chat.client.ChatClient <IP_ZT_S> 7002`
- May B: `java -cp out chat.client.ChatClient <IP_ZT_S> 7002`
- Tren A: `/nick mayA`
- Tren B: `/nick mayB`
- Tren A va B: `/join lop`
- Ket qua: tin nhan tieng Viet hien thi dung tren moi may; server in log ket noi.

## Buoc 2 - /join sang phong khac va /rooms
- Tren A: `/join phong2`
- Tren A: `/rooms`
- Ket qua: phong `lop` giam thanh vien; neu phong trong thi bi xoa; danh sach phong cap nhat dung.

## Buoc 3 - /whois
- Tren A: `/whois mayB`
- Ket qua: hien IP (thuoc mang khac may S hoac IP VPN), ten may, cong; du lieu lay tu Socket/InetAddress.

## Buoc 4 - /auto 20
- Dam bao A va B deu o phong `lop`.
- Tren A: `/auto 20`
- Tren B: `/auto 20`
- Ket qua: moi may bao nhan du so tin, dung thu tu tung nguoi; log server co ten tuyen (ClientHandler-1/2/3).

## Buoc 5 - Mat ket noi dot ngot
- Tat mang/VPN hoac dong cua so client tren A.
- Ket qua: server phat hien, xoa may A khoi phong, thong bao cho phong; server khong dung.

## Buoc 6 - SAFE_MODE = false
- May S chay: `java -Dsafe.mode=false -cp out chat.server.ChatServer`
- Cac may chay `/auto 20` trong phong `lop`.
- Mot may lien tuc `/join lop` va `/leave`.
- Ket qua: co the xuat hien ConcurrentModificationException hoac thieu tin nhan.

## Ghi chu
- Neu client khong ket noi duoc: kiem tra IP ZeroTier, firewall, cong 7002/8002.
- Co the dung UDP discovery: `java -cp out chat.client.ChatClient` (chi hieu qua cung mang).