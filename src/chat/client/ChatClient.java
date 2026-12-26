package chat.client;

import chat.common.AppConfig;
import chat.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Client chat console - nhom 02.
 * Tuyen chinh: doc ban phim va gui lenh. Tuyen phu: nhan va in tin nhan tu server.
 * TODO [Hoa]: /nick, /auto <n>, hien thi phong/tin nhan de doc, thoat khi mat ket noi.
 */
public class ChatClient {

    private final String host;
    private final int port;

    private Socket socket;
    private PrintWriter out;

    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : AppConfig.TCP_PORT;
        new ChatClient(host, port).start();
    }

    public void start() {
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), AppConfig.CONNECT_TIMEOUT_MS);
            System.out.println("Dia chi cuc bo: " + socket.getLocalAddress().getHostAddress()
                    + ":" + socket.getLocalPort());
            System.out.println("Dia chi server: " + socket.getInetAddress().getHostAddress()
                    + ":" + socket.getPort() + " (" + host + ")");

            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), AppConfig.CHARSET));
            out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), AppConfig.CHARSET), true);

            // Tuyen phu: nhan va in tin nhan tu server.
            Thread listener = new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        System.out.println(line);
                    }
                } catch (IOException e) {
                    System.out.println("Mat ket noi toi server: " + e.getMessage());
                }
            }, "ServerListener");
            listener.setDaemon(true);
            listener.start();

            // Tuyen chinh: doc ban phim va gui lenh.
            BufferedReader keyboard = new BufferedReader(
                    new InputStreamReader(System.in, AppConfig.CHARSET));
            String line;
            while ((line = keyboard.readLine()) != null) {
                out.println(line);
                out.flush();
                if (line.trim().startsWith(Protocol.QUIT)) {
                    // Cho mot chut de tuyen phu nhan duoc BYE truoc khi dong socket.
                    try {
                        Thread.sleep(300);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                    break;
                }
            }
        } catch (IOException e) {
            System.out.println("Khong ket noi duoc server " + host + ":" + port + " - " + e.getMessage());
        } finally {
            try {
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException ignored) {
            }
        }
    }
}
