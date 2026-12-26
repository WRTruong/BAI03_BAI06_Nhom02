package chat.server;

import chat.common.AppConfig;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

/**
 * Mot phong chat.
 * Quan ly thanh vien (toi da MAX_MEMBERS_PER_ROOM), lich su tin nhan gan nhat,
 * gui tin an toan khi nhieu tuyen cung thao tac.
 */
public class Room {

    private final String name;

    /** nick -> tuyen phuc vu cua thanh vien. */
    private final Map<String, ClientHandler> members;

    /** Lich su tin nhan gan nhat (toi da AppConfig.HISTORY_SIZE). */
    private final Deque<String> history = new ArrayDeque<>();

    /** Gioi han so thanh vien trong phong. */
    private final Semaphore slots = new Semaphore(AppConfig.MAX_MEMBERS_PER_ROOM, true);

    public Room(String name) {
        this.name = name;
        if (AppConfig.SAFE_MODE) {
            this.members = new ConcurrentHashMap<>();
        } else {
            // Unsafe: dung HashMap de co the nem ConcurrentModificationException khi race.
            this.members = new java.util.HashMap<>();
        }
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

    public boolean isEmpty() {
        return members.isEmpty();
    }

    /** Them thanh vien vao phong. Tra ve false neu phong da day hoac ten da co. */
    public boolean addMember(String nick, ClientHandler handler) {
        if (nick == null || handler == null) {
            return false;
        }
        if (AppConfig.SAFE_MODE) {
            if (!slots.tryAcquire()) {
                return false;
            }
            if (members.putIfAbsent(nick, handler) != null) {
                slots.release();
                return false;
            }
            return true;
        }
        // SAFE_MODE = false: khong gioi han / dong bo (demo race)
        members.put(nick, handler);
        return true;
    }

    /** Xoa thanh vien khoi phong. */
    public void removeMember(String nick) {
        if (nick == null) {
            return;
        }
        if (AppConfig.SAFE_MODE) {
            if (members.remove(nick) != null) {
                slots.release();
            }
        } else {
            members.remove(nick);
        }
    }

    /** Gui mot dong toi moi thanh vien trong phong. SAFE_MODE=true: snapshot an toan. */
    public void broadcast(String line) {
        if (AppConfig.SAFE_MODE) {
            List<ClientHandler> recipients = new ArrayList<>(members.values());
            for (ClientHandler client : recipients) {
                client.send(line);
            }
        } else {
            // Khong snapshot: co the nem ConcurrentModificationException khi /join,/leave cung luc.
            for (ClientHandler client : members.values()) {
                client.send(line);
            }
        }
    }

    /** Them tin vao lich su, giu toi da HISTORY_SIZE dong cuoi. */
    public void addHistory(String line) {
        if (line == null) {
            return;
        }
        if (AppConfig.SAFE_MODE) {
            synchronized (this) {
                while (history.size() >= AppConfig.HISTORY_SIZE) {
                    history.removeFirst();
                }
                history.addLast(line);
            }
        } else {
            while (history.size() >= AppConfig.HISTORY_SIZE) {
                history.removeFirst();
            }
            history.addLast(line);
        }
    }

    /** Tra ve ban sao lich su de gui cho nguoi moi vao phong. */
    public Deque<String> snapshotHistory() {
        if (AppConfig.SAFE_MODE) {
            synchronized (this) {
                return new ArrayDeque<>(history);
            }
        }
        return new ArrayDeque<>(history);
    }
}
