package chat.server;

import chat.common.AppConfig;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;

/**
 * Tuyen UDP: nhan goi tin tim server "WHERE_IS_CHAT_G02" gui bang broadcast
 * va tra loi "HERE_IS_CHAT_G02 <cong TCP>".
 */
public class UdpDiscovery implements Runnable {

    private static final int BUFFER_SIZE = 1024;

    private final ChatLogger logger;

    public UdpDiscovery(ChatLogger logger) {
        this.logger = logger;
    }

    @Override
    public void run() {
        try (DatagramSocket socket = new DatagramSocket(null)) {
            socket.setReuseAddress(true);
            socket.setBroadcast(true);
            socket.bind(new InetSocketAddress(AppConfig.UDP_PORT));
            logger.log("UDP discovery lang nghe cong " + AppConfig.UDP_PORT);

            byte[] buffer = new byte[BUFFER_SIZE];
            while (!socket.isClosed()) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(packet);
                } catch (IOException e) {
                    logger.log("loi nhan UDP: " + e.getMessage());
                    continue;
                }
                String msg = new String(packet.getData(), packet.getOffset(), packet.getLength(),
                        AppConfig.CHARSET).trim();
                InetAddress from = packet.getAddress();
                int fromPort = packet.getPort();
                logger.log("UDP nhan tu " + from.getHostAddress() + ":" + fromPort + ": " + msg);

                if (!AppConfig.UDP_DISCOVERY_MAGIC.equalsIgnoreCase(msg)) {
                    continue;
                }
                String reply = AppConfig.UDP_DISCOVERY_REPLY + " " + AppConfig.TCP_PORT;
                byte[] data = reply.getBytes(AppConfig.CHARSET);
                socket.send(new DatagramPacket(data, data.length, from, fromPort));
                logger.log("UDP tra loi " + from.getHostAddress() + ":" + fromPort + ": " + reply);
            }
        } catch (SocketException e) {
            logger.log("khong mo duoc cong UDP " + AppConfig.UDP_PORT + ": " + e.getMessage());
        } catch (IOException e) {
            logger.log("loi tuyen UDP: " + e.getMessage());
        }
    }
}
