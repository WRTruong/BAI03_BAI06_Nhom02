package chat.server;

import chat.common.AppConfig;
import chat.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Tuyen phuc vu mot client (moi client mot tuyen rieng).
 * Xu ly day du /nick, /join, /leave, /rooms, /who, /whois, /pm, /quit,
 * tin nhan phong va thong bao khi client mat ket noi dot ngot.
 */
public class ClientHandler implements Runnable {

    private static final int MAX_NAME_LENGTH = 20;
    private static final int MAX_MESSAGE_LENGTH = 1000;
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]+");

    private final Socket socket;
    private final ChatLogger logger;
    private final RoomManager roomManager;

    /** nick (chu thuong) -> tuyen phuc vu, dung chung cho ca server. */
    private final ConcurrentHashMap<String, ClientHandler> online;

    private BufferedReader in;
    private PrintWriter out;

    private volatile String nickname;
    private volatile Room currentRoom;

    public ClientHandler(Socket socket, ChatLogger logger, RoomManager roomManager,
                         ConcurrentHashMap<String, ClientHandler> online) {
        this.socket = socket;
        this.logger = logger;
        this.roomManager = roomManager;
        this.online = online;
    }

    public String getNickname() {
        return nickname;
    }

    public Socket getSocket() {
        return socket;
    }

    public synchronized void send(String line) {
        if (out != null) {
            out.println(line);
            out.flush();
        }
    }

    @Override
    public void run() {
        logger.log(socket, "ket noi moi");
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), AppConfig.CHARSET));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), AppConfig.CHARSET), true);

            send(AppConfig.BANNER);
            logger.log(socket, "da gui dong chao: " + AppConfig.BANNER);

            String line;
            boolean quit = false;
            while (!quit && (line = in.readLine()) != null) {
                logger.log(socket, "nhan: " + line);
                quit = handleLine(line);
            }
        } catch (IOException e) {
            logger.log(socket, "mat ket noi dot ngot: " + e.getMessage());
        } finally {
            cleanup();
        }
    }

    /** Don dep khi client thoat hoac mat ket noi: roi phong, bao phong, xoa ten, dong socket. */
    private void cleanup() {
        Room room = currentRoom;
        String nick = nickname;
        if (room != null && nick != null) {
            currentRoom = null;
            roomManager.leave(room, nick);
            String notice = "[" + room.getName() + "] " + nick + " da ngat ket noi";
            room.broadcast(notice);
            logger.log(socket, nick + " roi phong " + room.getName() + " do ngat ket noi");
        }
        if (nick != null) {
            online.remove(key(nick), this);
        }
        try {
            socket.close();
        } catch (IOException ignored) {
        }
        logger.log(socket, "dong ket noi");
    }

    /** Tra ve true neu client yeu cau thoat. */
    private boolean handleLine(String line) {
        String[] parts = Protocol.splitCommand(line);
        String cmd = parts[0];
        String args = parts[1];
        if (cmd.isEmpty()) {
            return false;
        }
        switch (cmd) {
            case Protocol.QUIT:
                handleQuit();
                return true;
            case Protocol.NICK:
                handleNick(args);
                return false;
            case Protocol.ROOMS:
                send(roomManager.listRooms());
                return false;
            case Protocol.JOIN:
                handleJoin(args);
                return false;
            case Protocol.LEAVE:
                handleLeave();
                return false;
            case Protocol.WHO:
                handleWho();
                return false;
            case Protocol.WHOIS:
                handleWhois(args);
                return false;
            case Protocol.PM:
                handlePm(args);
                return false;
            default:
                if (cmd.startsWith("/")) {
                    send(Protocol.ERR + " lenh khong ho tro: " + cmd);
                } else {
                    handleMessage(line);
                }
                return false;
        }
    }

    private void handleNick(String args) {
        String nick = args.trim();
        if (!isValidName(nick)) {
            send(Protocol.ERR + " ten khong hop le (1-" + MAX_NAME_LENGTH
                    + " ky tu chu, so, _ hoac -)");
            return;
        }
        if (currentRoom != null) {
            send(Protocol.ERR + " hay /leave phong " + currentRoom.getName() + " truoc khi doi ten");
            return;
        }
        if (nickname != null && nick.equalsIgnoreCase(nickname)) {
            send(Protocol.OK + " ten cua ban la " + nickname);
            return;
        }
        if (online.putIfAbsent(key(nick), this) != null) {
            send(Protocol.ERR + " ten da ton tai: " + nick);
            return;
        }
        String old = nickname;
        if (old != null) {
            online.remove(key(old), this);
        }
        nickname = nick;
        logger.log(socket, "dat ten: " + nick);
        send(Protocol.OK + " xin chao " + nick);
    }

    private void handleJoin(String args) {
        String roomName = args.trim();
        if (nickname == null) {
            send(Protocol.ERR + " hay dat ten truoc: /nick <ten>");
            return;
        }
        if (!isValidName(roomName)) {
            send(Protocol.ERR + " ten phong khong hop le (1-" + MAX_NAME_LENGTH
                    + " ky tu chu, so, _ hoac -)");
            return;
        }
        if (currentRoom != null) {
            send(Protocol.ERR + " ban dang o phong " + currentRoom.getName() + ", hay /leave truoc");
            return;
        }
        Room room = roomManager.getRooms().computeIfAbsent(roomName, Room::new);
        if (!roomManager.join(room, nickname, this)) {
            send(Protocol.ERR + " phong " + roomName + " da day (toi da "
                    + AppConfig.MAX_MEMBERS_PER_ROOM + " nguoi)");
            logger.log(socket, nickname + " vao phong " + roomName + " that bai");
            return;
        }
        currentRoom = room;
        send(Protocol.OK + " da vao phong " + roomName);

        Deque<String> history = room.snapshotHistory();
        if (history != null && !history.isEmpty()) {
            send("HISTORY " + roomName + " (" + history.size() + " tin gan nhat)");
            for (String h : history) {
                send(h);
            }
        }

        room.broadcast("[" + roomName + "] " + nickname + " da vao phong");
        logger.log(socket, nickname + " vao phong " + roomName);
    }

    private void handleLeave() {
        Room room = currentRoom;
        String nick = nickname;
        if (room == null || nick == null) {
            send(Protocol.ERR + " ban chua o phong nao");
            return;
        }
        currentRoom = null;
        roomManager.leave(room, nick);
        send(Protocol.OK + " da roi phong " + room.getName());
        room.broadcast("[" + room.getName() + "] " + nick + " da roi phong");
        logger.log(socket, nick + " roi phong " + room.getName());
    }

    private void handleWho() {
        Room room = currentRoom;
        String nick = nickname;
        if (room == null || nick == null) {
            send(Protocol.ERR + " ban chua vao phong nao");
            return;
        }
        List<String> members = new ArrayList<>(room.getMembers().keySet());
        members.sort(String.CASE_INSENSITIVE_ORDER);
        send("WHO " + room.getName() + " (" + members.size() + "): " + String.join(", ", members));
    }

    private void handleWhois(String args) {
        String target = args.trim();
        if (target.isEmpty()) {
            send(Protocol.ERR + " cu phap: /whois <ten>");
            return;
        }
        ClientHandler other = online.get(key(target));
        if (other == null) {
            send(Protocol.ERR + " khong tim thay: " + target);
            return;
        }
        Socket s = other.socket;
        InetAddress addr = s.getInetAddress();
        String roomName = other.currentRoom != null ? other.currentRoom.getName() : "chua vao phong";
        send("WHOIS " + other.nickname
                + " ip=" + addr.getHostAddress()
                + " host=" + addr.getHostName()
                + " port=" + s.getPort()
                + " room=" + roomName);
        logger.log(socket, "xem thong tin " + other.nickname);
    }

    private void handlePm(String args) {
        if (nickname == null) {
            send(Protocol.ERR + " hay dat ten truoc: /nick <ten>");
            return;
        }
        String[] pair = Protocol.splitCommand(args);
        String target = pair[0];
        String content = pair[1];
        if (target.isEmpty() || content.isEmpty()) {
            send(Protocol.ERR + " cu phap: /pm <ten> <noi dung>");
            return;
        }
        if (content.length() > MAX_MESSAGE_LENGTH) {
            send(Protocol.ERR + " tin nhan qua dai (toi da " + MAX_MESSAGE_LENGTH + " ky tu)");
            return;
        }
        ClientHandler other = online.get(key(target));
        if (other == null) {
            send(Protocol.ERR + " khong tim thay: " + target);
            return;
        }
        if (other == this) {
            send(Protocol.ERR + " khong the gui tin rieng cho chinh minh");
            return;
        }
        other.send("[PM] " + nickname + " -> " + other.nickname + ": " + content);
        send(Protocol.OK + " PM -> " + other.nickname + ": " + content);
        logger.log(socket, nickname + " gui PM toi " + other.nickname + ": " + content);
    }

    private void handleMessage(String raw) {
        if (nickname == null) {
            send(Protocol.ERR + " hay dat ten truoc: /nick <ten>");
            return;
        }
        Room room = currentRoom;
        if (room == null) {
            send(Protocol.ERR + " ban chua vao phong nao, dung /join <phong>");
            return;
        }
        String content = raw.trim();
        if (content.isEmpty()) {
            return;
        }
        if (content.length() > MAX_MESSAGE_LENGTH) {
            send(Protocol.ERR + " tin nhan qua dai (toi da " + MAX_MESSAGE_LENGTH + " ky tu)");
            return;
        }
        String line = "[" + room.getName() + "] " + nickname + ": " + content;
        room.addHistory(line);
        room.broadcast(line);
        logger.log(socket, "tin trong phong " + room.getName() + ": " + content);
    }

    private void handleQuit() {
        Room room = currentRoom;
        String nick = nickname;
        if (room != null && nick != null) {
            currentRoom = null;
            roomManager.leave(room, nick);
            room.broadcast("[" + room.getName() + "] " + nick + " da thoat");
            logger.log(socket, nick + " thoat khoi phong " + room.getName());
        }
        send(Protocol.BYE);
    }

    private static boolean isValidName(String name) {
        return name != null && !name.isEmpty()
                && name.length() <= MAX_NAME_LENGTH
                && VALID_NAME.matcher(name).matches();
    }

    private static String key(String nick) {
        return nick.toLowerCase(Locale.ROOT);
    }
}
