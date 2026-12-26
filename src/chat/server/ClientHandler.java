package chat.server;

import chat.common.AppConfig;
import chat.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Tuyen phuc vu mot client (moi client mot tuyen rieng).
 * TODO [Truong]: xu ly day du /nick, /join, /leave, /rooms, /who, /whois, /pm, /quit,
 * thong bao khi client mat ket noi dot ngot.
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final ChatLogger logger;
    private final RoomManager roomManager;

    private BufferedReader in;
    private PrintWriter out;

    private String nickname;
    private Room currentRoom;

    public ClientHandler(Socket socket, ChatLogger logger, RoomManager roomManager) {
        this.socket = socket;
        this.logger = logger;
        this.roomManager = roomManager;
    }

    public String getNickname() {
        return nickname;
    }

    public Socket getSocket() {
        return socket;
    }

    public void send(String line) {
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
            logger.log(socket, "loi/doc ket noi: " + e.getMessage());
        } finally {
            // TODO [Truong]: roi phong, thong bao cho phong, dong socket an toan.
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            logger.log(socket, "dong ket noi");
        }
    }

    /** Tra ve true neu client yeu cau thoat. */
    private boolean handleLine(String line) throws IOException {
        String[] parts = Protocol.splitCommand(line);
        String cmd = parts[0];
        if (cmd.isEmpty()) {
            return false;
        }
        switch (cmd) {
            case Protocol.QUIT:
                send(Protocol.BYE);
                return true;
            case Protocol.NICK:
                // TODO [Truong]: dat ten, kiem tra trung.
                send(Protocol.ERR + " chuc nang chua ho tro: " + cmd);
                return false;
            case Protocol.ROOMS:
                // TODO [Truong]: goi roomManager.listRooms().
                send(Protocol.ERR + " chuc nang chua ho tro: " + cmd);
                return false;
            case Protocol.JOIN:
            case Protocol.LEAVE:
            case Protocol.WHO:
            case Protocol.WHOIS:
            case Protocol.PM:
                // TODO [Truong] + [Nghi]: dieu phoi den RoomManager/Room.
                send(Protocol.ERR + " chuc nang chua ho tro: " + cmd);
                return false;
            default:
                // TODO [Truong]: tin nhan thuong gui toi moi thanh vien trong phong.
                send(Protocol.ERR + " chua vao phong nao, hoac chuc nang chua ho tro");
                return false;
        }
    }
}
