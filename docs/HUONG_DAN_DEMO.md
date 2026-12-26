# Huong dan chay demo BT03 (3 may ZeroTier)

## Chuan bi
- May S: chay server.
- May A, may B: chay client.
- Ghi IP ZeroTier cua 3 may.

## Lenh chay
- May S: `java -cp out chat.server.ChatServer`
- May A/B: `java -cp out chat.client.ChatClient <IP_ZT_S> 7002`

## Cac buoc demo
1. Ping/tracert tu A, B toi S.
2. /nick, /join lop tren A va B.
3. Mot may /join sang phong khac, /rooms.
4. /whois <ten may khac>.
5. Ca hai may /auto 20 trong phong lop.
6. Ngat ket noi dot ngot mot may, quan sat server xoa khoi phong.
7. (Tuy chon) SAFE_MODE=false: /auto + /join,/leave lien tuc.

## Kiem tra
- Log server: TCP 7002, UDP 8002.
- Mo cong TCP 7002, UDP 8002 neu firewall chan.