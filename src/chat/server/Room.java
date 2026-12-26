package chat.server;

import chat.common.AppConfig;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mot phong chat.
 * TODO [Nghi]: cai dat thanh vien, gioi han 10 nguoi/phong (Semaphore hoac kiem tra dong bo),
 * lich su 10 tin nhan gan nhat, dong bo khi gui tin va khi vao/roi phong.
 */
public class Room {

    private final String name;

    /** nick -> tuyen phuc vu cua thanh vien. */
    private final Map<String, ClientHandler> members = new ConcurrentHashMap<>();

    /** Lich su tin nhan gan nhat (toi da AppConfig.HISTORY_SIZE). */
    private final Deque<String> history = new ArrayDeque<>();

    public Room(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public Map<String, ClientHandler> getMembers() {
        return members;
    }

    public boolean isFull() {
        return members.size() >= AppConfig.MAX_MEMBERS_PER_ROOM;
    }

    /** TODO [Nghi]: gui mot dong toi moi thanh vien trong phong, an toan voi ConcurrentModificationException. */
    public void broadcast(String line) {
        // TODO
    }

    /** TODO [Nghi]: them tin vao lich su, giu toi da HISTORY_SIZE dong cuoi. */
    public void addHistory(String line) {
        // TODO
    }

    /** TODO [Nghi]: tra ve ban sao lich su de gui cho nguoi moi vao phong. */
    public Deque<String> snapshotHistory() {
        // TODO
        return new ArrayDeque<>();
    }
}
