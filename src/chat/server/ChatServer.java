package chat.server;

import chat.common.AppConfig;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Server chat nhieu phong - nhom 02.
 * Tuyen chinh: lang nghe va chap nhan ket noi. Moi client: mot tuyen ClientHandler.
 * Tuyen UDP: tra loi goi tin tim server WHERE_IS_CHAT_G02.
 */
public class ChatServer {

    private final ChatLogger logger = new ChatLogger();
    private final RoomManager roomManager = new RoomManager();
    private final ConcurrentHashMap<String, ClientHandler> online = new ConcurrentHashMap<>();
    private final AtomicInteger threadCounter = new AtomicInteger(1);

    public static void main(String[] args) {
        new ChatServer().start();
    }

    public void start() {
        System.out.println(AppConfig.BANNER);
        System.out.println("TCP port: " + AppConfig.TCP_PORT + ", UDP port: " + AppConfig.UDP_PORT
                + ", SAFE_MODE=" + AppConfig.SAFE_MODE);

        Thread udpThread = new Thread(new UdpDiscovery(logger), "UdpDiscovery");
        udpThread.setDaemon(true);
        udpThread.start();

        try (ServerSocket serverSocket = new ServerSocket(AppConfig.TCP_PORT)) {
            logger.log("Server khoi dong, dang lang nghe cong " + AppConfig.TCP_PORT);
            while (true) {
                Socket client = serverSocket.accept();
                String threadName = "ClientHandler-" + threadCounter.getAndIncrement();
                ClientHandler handler = new ClientHandler(client, logger, roomManager, online);
                Thread t = new Thread(handler, threadName);
                t.start();
                logger.log(client, "chap nhan ket noi, tuyen " + threadName);
            }
        } catch (SocketTimeoutException e) {
            logger.log("timeout khi cho ket noi");
        } catch (IOException e) {
            logger.log("loi server: " + e.getMessage());
        } finally {
            logger.close();
        }
    }
}
