package chat.test;

import chat.common.AppConfig;
import chat.server.ChatLogger;
import chat.server.ClientHandler;
import chat.server.Room;
import chat.server.RoomManager;

import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;

/** Kiem tra gioi han 10 nguoi/phong (chay doc lap, khong can server). */
public class MemberLimitTest {

    public static void main(String[] args) {
        RoomManager manager = new RoomManager();
        Room room = new Room("lop");
        ConcurrentHashMap<String, ClientHandler> online = new ConcurrentHashMap<>();
        ChatLogger logger = new ChatLogger();

        int ok = 0;
        for (int i = 1; i <= 11; i++) {
            ClientHandler h = new ClientHandler(null, logger, manager, online);
            boolean joined = manager.join(room, "user" + i, h);
            if (i <= AppConfig.MAX_MEMBERS_PER_ROOM) {
                if (!joined) {
                    fail("user" + i + " phai vao duoc phong");
                }
                ok++;
            } else {
                if (joined) {
                    fail("user" + i + " khong duoc vao khi phong da day");
                }
            }
        }

        if (room.getMembers().size() != AppConfig.MAX_MEMBERS_PER_ROOM) {
            fail("so thanh vien phai la " + AppConfig.MAX_MEMBERS_PER_ROOM
                    + " nhung la " + room.getMembers().size());
        }

        System.out.println("PASS: gioi han " + AppConfig.MAX_MEMBERS_PER_ROOM
                + " nguoi/phong (" + ok + " vao duoc, nguoi thu 11 bi tu choi, hien co "
                + room.getMembers().size() + " nguoi).");
    }

    private static void fail(String msg) {
        System.out.println("FAIL: " + msg);
        System.exit(1);
    }
}
