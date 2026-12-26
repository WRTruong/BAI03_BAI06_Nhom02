package chat.server;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quan ly tat ca phong chat dung chung tren server.
 * TODO [Nghi]: cai dat join/leave/rooms/who/whois/pm, tao phong moi khi can,
 * xoa phong khi khong con thanh vien, an toan khi nhieu tuyen cung thao tac.
 */
public class RoomManager {

    /** ten phong -> phong. */
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();

    public Map<String, Room> getRooms() {
        return rooms;
    }

    /** TODO [Nghi]: tra ve danh sach phong va so thanh vien, dang "ROOMS lop(3) ...". */
    public String listRooms() {
        if (rooms.isEmpty()) {
            return "ROOMS";
        }

        List<String> roomList = new ArrayList<>();

        for (Room room : rooms.values()) {
            String roomInfo = room.getName()
                    + "(" + room.getMembers().size() + ")";

            roomList.add(roomInfo);
        }

        // Sap xep ten phong de ket qua hien thi on dinh.
        Collections.sort(roomList, String.CASE_INSENSITIVE_ORDER);

        return "ROOMS " + String.join(" ", roomList);
    }

    /** TODO [Nghi]: them thanh vien vao phong (tao phong neu chua co), kiem tra gioi han 10. */
    public boolean join(Room room, String nick, ClientHandler handler) {
        if (room == null || nick == null || handler == null) {
            return false;
        }

        // Dam bao phong dang duoc quan ly boi RoomManager.
        Room existingRoom = rooms.putIfAbsent(room.getName(), room);

        // Neu phong da bi thay the boi mot doi tuong Room khac,
        // khong cho phep them vao phong cu.
        if (existingRoom != null && existingRoom != room) {
            return false;
        }

        // Them thanh vien vao phong.
        boolean added = room.addMember(nick, handler);

        // Neu them that bai va phong moi tao dang rong,
        // xoa phong khoi danh sach quan ly.
        if (!added && room.isEmpty()) {
            rooms.remove(room.getName(), room);
        }

        return added;
    }

    /** TODO [Nghi]: xoa thanh vien, xoa phong neu phong rong. */
    public void leave(Room room, String nick) {
        if (room == null || nick == null) {
            return;
        }

        // Xoa thanh vien.
        room.removeMember(nick);

        // Neu phong rong thi xoa khoi danh sach.
        if (room.isEmpty()) {
            rooms.remove(room.getName(), room);
        }
    }
}
