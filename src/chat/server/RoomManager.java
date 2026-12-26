package chat.server;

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
        // TODO
        return "ROOMS";
    }

    /** TODO [Nghi]: them thanh vien vao phong (tao phong neu chua co), kiem tra gioi han 10. */
    public boolean join(Room room, String nick, ClientHandler handler) {
        // TODO
        return false;
    }

    /** TODO [Nghi]: xoa thanh vien, xoa phong neu phong rong. */
    public void leave(Room room, String nick) {
        // TODO
    }
}
