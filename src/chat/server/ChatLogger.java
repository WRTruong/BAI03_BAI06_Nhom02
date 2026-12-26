package chat.server;

import chat.common.AppConfig;

import java.io.BufferedWriter;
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
 * - synchronized: an toan khi nhieu tuyen ClientHandler cung ghi log.
 * - BufferedWriter mo mot lan: ghi nhanh, khong mo/dong file moi lan.
 * - getHostName() co try/catch: tranh treo DNS voi IP ZeroTier/4G.
 */
public class ChatLogger {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final Path LOG_FILE = Paths.get("logs", "server.log");

    private final BufferedWriter writer;

    public ChatLogger() {
        BufferedWriter w = null;
        try {
            Files.createDirectories(LOG_FILE.getParent());
            w = Files.newBufferedWriter(LOG_FILE, AppConfig.CHARSET,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("[LOG] Khong mo duoc tep log: " + e.getMessage());
        }
        this.writer = w;
    }

    /** Ghi mot su kien voi thong tin client. */
    public synchronized void log(Socket client, String event) {
        String ip = "?";
        String host = "?";
        int port = -1;
        if (client != null) {
            InetAddress addr = client.getInetAddress();
            ip = addr.getHostAddress();
            try {
                host = addr.getHostName();
            } catch (Exception e) {
                host = ip; // fallback: dung IP neu khong phan giai duoc ten may
            }
            port = client.getPort();
        }
        String line = String.format("%s | %s | %s (%s):%d | %s",
                LocalDateTime.now().format(FMT),
                Thread.currentThread().getName(),
                ip, host, port, event);
        System.out.println(line);
        if (writer != null) {
            try {
                writer.write(line);
                writer.newLine();
                writer.flush();
            } catch (IOException e) {
                System.out.println("[LOG] Khong ghi duoc tep log: " + e.getMessage());
            }
        }
    }

    public synchronized void log(String event) {
        log(null, event);
    }

    /** Dong tep log khi server dung. */
    public synchronized void close() {
        if (writer != null) {
            try {
                writer.flush();
                writer.close();
            } catch (IOException e) {
                System.out.println("[LOG] Khong dong duoc tep log: " + e.getMessage());
            }
        }
    }
}
