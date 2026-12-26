package chat.server;

import chat.common.AppConfig;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Ghi log server: thoi gian, ten tuyen, IP / ten may / cong client, noi dung su kien.
 * TODO [Phuong]: bo sung ghi ra tep logs/server.log, kiem tra dong bo khi nhieu tuyen ghi cung luc.
 */
public class ChatLogger {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final Path LOG_FILE = Paths.get("logs", "server.log");

    public ChatLogger() {
        try {
            Files.createDirectories(LOG_FILE.getParent());
        } catch (IOException e) {
            System.out.println("[LOG] Khong tao duoc thu muc logs: " + e.getMessage());
        }
    }

    /** Ghi mot su kien voi thong tin client. */
    public synchronized void log(Socket client, String event) {
        String ip = "?";
        String host = "?";
        int port = -1;
        if (client != null) {
            InetAddress addr = client.getInetAddress();
            ip = addr.getHostAddress();
            host = addr.getHostName();
            port = client.getPort();
        }
        String line = String.format("%s | %s | %s (%s):%d | %s",
                LocalDateTime.now().format(FMT),
                Thread.currentThread().getName(),
                ip, host, port, event);
        System.out.println(line);
        try {
            Files.writeString(LOG_FILE, line + System.lineSeparator(), AppConfig.CHARSET,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("[LOG] Khong ghi duoc tep log: " + e.getMessage());
        }
    }

    public synchronized void log(String event) {
        log(null, event);
    }
}
