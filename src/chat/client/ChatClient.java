package chat.client;

import chat.common.AppConfig;
import chat.common.Protocol;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Client chat console - nhom 02 (phan cong: Nguyen Dinh Hoa).
 * - Tuyen chinh: doc ban phim va gui lenh (/nick, /join, tin nhan, /auto <n>, /reconnect, /quit).
 * - Tuyen phu ServerListener: nhan va in tin nhan tu server, dem tin /auto,
 *   phat hien mat ket noi.
 * - Mat ket noi: bao ro cho nguoi dung va cho phep ket noi lai bang /reconnect.
 */
public class ChatClient {

    private static final String CMD_RECONNECT = "/reconnect";
    private static final String CMD_HELP = "/help";
    private static final String CMD_STATS = "/stats";
    private static final String CMD_THOAT = "/thoat";

    private static final String AUTO_PREFIX = "AUTO ";

    /** So tin toi da cho mot lan /auto. */
    private static final int AUTO_MAX = 1000;

    /** Cho tin nhan /auto tu cac may khac truyen ve truoc khi in thong ke (ms). */
    private static final int AUTO_REPORT_DELAY_MS = 1500;

    /** Cho tuyen phu nhan BYE truoc khi dong socket (ms). */
    private static final long QUIT_WAIT_MS = 300;

    /** Dong tin /auto do server gui ve: "[phong] ten: AUTO <so thu tu>". */
    private static final Pattern AUTO_LINE =
            Pattern.compile("^\\[([^\\]]+)\\] ([^:]+): AUTO (\\d+)$");

    /** Phan hoi dat ten thanh cong: "OK xin chao <nick>" hoac "OK ten cua ban la <nick>". */
    private static final Pattern NICK_OK =
            Pattern.compile("^OK (?:xin chao|ten cua ban la) (\\S+)$");

    private final String host;
    private final int port;

    /** Khoa in ra console de tuyen chinh va tuyen phu khong chen dong. */
    private final Object consoleLock = new Object();

    /** Khoa gui lenh. */
    private final Object sendLock = new Object();

    /** Du lieu cua phien dang ket noi. */
    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile boolean connected;

    private volatile boolean running = true;

    /** true khi nguoi dung chu dong thoat (/quit): khong bao "mat ket noi". */
    private volatile boolean quitting;

    /** Ten cua chinh minh (lay tu phan hoi OK cua server). */
    private volatile String myNick;

    /** Thong ke tin /auto nhan duoc theo tung nguoi gui. */
    private final Map<String, SenderStats> autoStats = new LinkedHashMap<>();

    public ChatClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public static void main(String[] args) {
        String host;
        int port;
        if (args.length == 0) {
            System.out.println("Dang tim server bang UDP broadcast (cong " + AppConfig.UDP_PORT + ") ...");
            InetSocketAddress found = discoverServer();
            if (found == null) {
                System.out.println("Khong tim thay server. Hay chay: java chat.client.ChatClient <dia-chi-server> [cong]");
                return;
            }
            host = found.getAddress().getHostAddress();
            port = found.getPort();
            System.out.println("Tim thay server: " + host + ":" + port);
        } else {
            host = args[0];
            port = args.length > 1 ? Integer.parseInt(args[1]) : AppConfig.TCP_PORT;
        }
        new ChatClient(host, port).start();
    }

    /** Tim server bang UDP broadcast. Tra ve null neu khong nhan duoc tra loi. */
    private static InetSocketAddress discoverServer() {
        DatagramSocket socket = null;
        try {
            socket = new DatagramSocket();
            socket.setBroadcast(true);
            socket.setSoTimeout(3000);
            byte[] data = AppConfig.UDP_DISCOVERY_MAGIC.getBytes(AppConfig.CHARSET);
            InetAddress broadcast = InetAddress.getByName("255.255.255.255");
            socket.send(new DatagramPacket(data, data.length, broadcast, AppConfig.UDP_PORT));
            try {
                socket.send(new DatagramPacket(data, data.length,
                        InetAddress.getByName("127.0.0.1"), AppConfig.UDP_PORT));
            } catch (Exception ignored) {
            }

            byte[] buf = new byte[1024];
            DatagramPacket recv = new DatagramPacket(buf, buf.length);
            socket.receive(recv);
            String msg = new String(recv.getData(), recv.getOffset(), recv.getLength(),
                    AppConfig.CHARSET).trim();
            if (msg.startsWith(AppConfig.UDP_DISCOVERY_REPLY)) {
                String[] parts = msg.split("\\s+");
                int p = AppConfig.TCP_PORT;
                if (parts.length > 1) {
                    try {
                        p = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException ignored) {
                    }
                }
                return new InetSocketAddress(recv.getAddress(), p);
            }
        } catch (Exception e) {
            // bo qua: tra ve null
        } finally {
            if (socket != null) {
                socket.close();
            }
        }
        return null;
    }

    public void start() {
        BufferedReader keyboard = new BufferedReader(
                new InputStreamReader(System.in, AppConfig.CHARSET));

        printHelp();
        if (!connectUntilReady(keyboard)) {
            closeSession();
            return;
        }

        try {
            while (running) {
                String line;
                try {
                    line = keyboard.readLine();
                } catch (IOException e) {
                    break;
                }
                if (line == null) {
                    break;
                }
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                handleInput(trimmed);
            }
        } finally {
            quitting = true;
            if (connected) {
                sendLine(Protocol.QUIT);
                sleep(QUIT_WAIT_MS);
            }
            closeSession();
        }
    }

    // ------------------------------------------------------------------
    // Xu ly lenh tu ban phim (tuyen chinh)
    // ------------------------------------------------------------------

    private void handleInput(String trimmed) {
        if (trimmed.equalsIgnoreCase(CMD_RECONNECT)) {
            if (connected) {
                println("Van dang ket noi toi server.");
            } else {
                reconnect();
            }
            return;
        }

        if (trimmed.equalsIgnoreCase(Protocol.QUIT) || trimmed.equalsIgnoreCase(CMD_THOAT)) {
            quitting = true;
            if (connected) {
                sendLine(Protocol.QUIT);
                sleep(QUIT_WAIT_MS);
            }
            running = false;
            return;
        }

        if (trimmed.equalsIgnoreCase(CMD_HELP)) {
            printHelp();
            return;
        }

        if (trimmed.equalsIgnoreCase(CMD_STATS)) {
            printAutoReport(0);
            return;
        }

        String[] parts = Protocol.splitCommand(trimmed);
        if (Protocol.AUTO.equals(parts[0])) {
            runAuto(parts[1]);
            return;
        }

        if (!connected) {
            println("Chua ket noi toi server. Go " + CMD_RECONNECT + " de ket noi lai hoac "
                    + Protocol.QUIT + " de thoat.");
            return;
        }

        // Cac lenh khac (/nick, /join, /leave, /rooms, /who, /whois, /pm, noi dung tin) gui nguyen dong.
        sendLine(trimmed);
    }

    /** /auto <n>: gui n tin "AUTO 1..n" cach nhau AppConfig.AUTO_DELAY_MS. */
    private void runAuto(String args) {
        if (!connected) {
            println("Chua ket noi toi server. Go " + CMD_RECONNECT + " de ket noi lai.");
            return;
        }
        String a = args.trim();
        int n;
        if (a.isEmpty()) {
            n = AppConfig.AUTO_MESSAGE_COUNT;
        } else {
            try {
                n = Integer.parseInt(a);
            } catch (NumberFormatException e) {
                println("Cu phap: /auto <so tin>, vi du /auto " + AppConfig.AUTO_MESSAGE_COUNT);
                return;
            }
        }
        if (n < 1 || n > AUTO_MAX) {
            println("So tin /auto phai tu 1 den " + AUTO_MAX + ".");
            return;
        }

        println("Bat dau /auto " + n + ": gui " + n + " tin, cach nhau "
                + AppConfig.AUTO_DELAY_MS + " ms ...");
        int sent = 0;
        for (int i = 1; i <= n; i++) {
            if (!sendLine(AUTO_PREFIX + i)) {
                break;
            }
            sent++;
            if (i < n && !sleep(AppConfig.AUTO_DELAY_MS)) {
                break;
            }
        }
        if (sent < n) {
            println("Da gui " + sent + "/" + n + " tin AUTO - bi ngat do mat ket noi.");
            return;
        }
        println("Da gui " + sent + "/" + n + " tin AUTO.");
        scheduleAutoReport(n);
    }

    private void scheduleAutoReport(int myAutoCount) {
        Thread reporter = new Thread(() -> {
            if (!sleep(AUTO_REPORT_DELAY_MS)) {
                return;
            }
            printAutoReport(myAutoCount);
        }, "AutoReport");
        reporter.setDaemon(true);
        reporter.start();
    }

    /** In so tin /auto nhan duoc tu tung nguoi gui va kiem tra du tin, dung thu tu. */
    private void printAutoReport(int myAutoCount) {
        String me = myNick;
        StringBuilder sb = new StringBuilder();
        int otherSenders = 0;
        int otherTotal = 0;
        boolean allInOrder = true;

        synchronized (autoStats) {
            sb.append("=== Thong ke tin /auto nhan duoc ===").append(System.lineSeparator());
            if (autoStats.isEmpty()) {
                sb.append("  Chua nhan duoc tin AUTO nao.").append(System.lineSeparator());
            }
            for (Map.Entry<String, SenderStats> e : autoStats.entrySet()) {
                String sender = e.getKey();
                SenderStats st = e.getValue();
                boolean mine = me != null && me.equalsIgnoreCase(sender);
                sb.append("  ").append(sender).append(mine ? " (minh)" : "")
                        .append(": nhan ").append(st.count).append("/").append(st.lastSeq)
                        .append(" tin, ")
                        .append(st.inOrder ? "dung thu tu" : "SAI THU TU hoac TRUNG")
                        .append(System.lineSeparator());
                if (!mine) {
                    otherSenders++;
                    otherTotal += st.count;
                    if (!st.inOrder) {
                        allInOrder = false;
                    }
                }
            }
            if (myAutoCount > 0) {
                int expected = myAutoCount * otherSenders;
                sb.append("  Du kien: ").append(myAutoCount).append(" tin x ").append(otherSenders)
                        .append(" may khac = ").append(expected).append(" tin; thuc nhan tu may khac: ")
                        .append(otherTotal).append(" tin.").append(System.lineSeparator());
                sb.append("  Ket luan: ")
                        .append(otherTotal == expected && allInOrder
                                ? "DU TIN, DUNG THU TU"
                                : "CHUA DU TIN hoac SAI THU TU")
                        .append(System.lineSeparator());
            }
        }
        println(sb.toString());
    }

    private void recordAuto(String sender, int seq) {
        synchronized (autoStats) {
            SenderStats st = autoStats.get(sender);
            if (st == null) {
                st = new SenderStats();
                autoStats.put(sender, st);
            }
            st.count++;
            st.lastSeq = Math.max(st.lastSeq, seq);
            if (seq != st.count) {
                st.inOrder = false;
            }
        }
    }

    // ------------------------------------------------------------------
    // Tuyen phu ServerListener
    // ------------------------------------------------------------------

    private void listen(Socket session, BufferedReader input) {
        String reason = "server da dong ket noi";
        try {
            String line;
            while ((line = input.readLine()) != null) {
                handleServerLine(line);
            }
        } catch (SocketException e) {
            reason = e.getMessage() != null ? e.getMessage() : "socket dong";
        } catch (IOException e) {
            reason = e.getMessage() != null ? e.getMessage() : "loi doc du lieu";
        } finally {
            if (socket == session) {
                synchronized (sendLock) {
                    if (socket == session) {
                        connected = false;
                        out = null;
                    }
                }
                closeQuietly(session);
                myNick = null;
                if (!quitting) {
                    println("");
                    println("[!] MAT KET NOI TOI SERVER: " + reason);
                    println("[!] Go " + CMD_RECONNECT + " de ket noi lai hoac " + Protocol.QUIT
                            + " de thoat.");
                }
            }
        }
    }

    private void handleServerLine(String line) {
        String trimmed = line.trim();

        Matcher nick = NICK_OK.matcher(trimmed);
        if (nick.matches()) {
            myNick = nick.group(1);
        }

        Matcher auto = AUTO_LINE.matcher(trimmed);
        if (auto.matches()) {
            try {
                recordAuto(auto.group(2).trim(), Integer.parseInt(auto.group(3)));
            } catch (NumberFormatException ignored) {
                // dong khong hop le: bo qua phan thong ke
            }
        }

        println(line);
    }

    // ------------------------------------------------------------------
    // Ket noi / ket noi lai
    // ------------------------------------------------------------------

    /** Thu ket noi; neu that bai thi cho nguoi dung go /reconnect. Tra ve false neu nguoi dung thoat. */
    private boolean connectUntilReady(BufferedReader keyboard) {
        if (connect()) {
            return true;
        }
        println("Khong ket noi duoc server. Nhap " + CMD_RECONNECT + " de thu lai, "
                + Protocol.QUIT + " de thoat.");
        while (true) {
            String line;
            try {
                line = keyboard.readLine();
            } catch (IOException e) {
                return false;
            }
            if (line == null) {
                return false;
            }
            String trimmed = line.trim();
            if (trimmed.equalsIgnoreCase(Protocol.QUIT) || trimmed.equalsIgnoreCase(CMD_THOAT)) {
                return false;
            }
            if (trimmed.equalsIgnoreCase(CMD_RECONNECT)) {
                if (connect()) {
                    return true;
                }
                println("Van khong ket noi duoc. Nhap " + CMD_RECONNECT + " de thu lai, "
                        + Protocol.QUIT + " de thoat.");
            } else {
                println("Nhap " + CMD_RECONNECT + " de thu lai, " + Protocol.QUIT + " de thoat.");
            }
        }
    }

    private void reconnect() {
        println("Dang ket noi lai toi server " + host + ":" + port + " ...");
        if (connect()) {
            println("Da ket noi lai. Hay gui lai /nick <ten> va /join <phong> neu can.");
        } else {
            println("Khong ket noi lai duoc. Go " + CMD_RECONNECT + " de thu lai.");
        }
    }

    private boolean connect() {
        Socket s = null;
        try {
            InetAddress serverAddr = InetAddress.getByName(host);
            println("Dang ket noi toi server " + host + " (" + serverAddr.getHostAddress() + "):"
                    + port + " ...");

            s = new Socket();
            s.connect(new InetSocketAddress(serverAddr, port), AppConfig.CONNECT_TIMEOUT_MS);
            s.setTcpNoDelay(true);

            final Socket session = s;
            BufferedReader input = new BufferedReader(
                    new InputStreamReader(session.getInputStream(), AppConfig.CHARSET));
            PrintWriter output = new PrintWriter(
                    new OutputStreamWriter(session.getOutputStream(), AppConfig.CHARSET), true);

            synchronized (sendLock) {
                socket = session;
                out = output;
                connected = true;
            }

            println("Dia chi cuc bo: " + session.getLocalAddress().getHostAddress() + ":"
                    + session.getLocalPort());
            println("Dia chi server: " + session.getInetAddress().getHostAddress() + ":"
                    + session.getPort() + " (" + session.getInetAddress().getHostName() + ")");
            println("Da ket noi toi server " + host + ":" + port + ".");

            Thread listener = new Thread(() -> listen(session, input), "ServerListener");
            listener.setDaemon(true);
            listener.start();
            return true;
        } catch (IOException e) {
            if (s != null) {
                closeQuietly(s);
            }
            println("Khong ket noi duoc server " + host + ":" + port + " - " + e.getMessage());
            return false;
        }
    }

    private boolean sendLine(String line) {
        synchronized (sendLock) {
            if (!connected || out == null) {
                return false;
            }
            out.println(line);
            out.flush();
            return !out.checkError();
        }
    }

    private void closeSession() {
        Socket s;
        synchronized (sendLock) {
            s = socket;
            socket = null;
            out = null;
            connected = false;
        }
        if (s != null) {
            closeQuietly(s);
        }
    }

    // ------------------------------------------------------------------
    // Tien ich
    // ------------------------------------------------------------------

    private void println(String text) {
        synchronized (consoleLock) {
            System.out.println(text);
        }
    }

    private void printHelp() {
        println(AppConfig.BANNER + " - client chat nhom G" + AppConfig.GROUP_CODE);
        println("Lenh:");
        println("  /nick <ten>            dat ten (khong trung)");
        println("  /join <phong>          vao phong (tu tao neu chua co)");
        println("  /rooms                 danh sach phong");
        println("  /who                   thanh vien trong phong");
        println("  /whois <ten>           IP, ten may, cong cua mot nguoi");
        println("  /pm <ten> <noi dung>   tin nhan rieng");
        println("  /leave                 roi phong");
        println("  /auto <n>              gui n tin AUTO 1..n, cach nhau "
                + AppConfig.AUTO_DELAY_MS + " ms");
        println("  /stats                 xem thong ke tin /auto nhan duoc");
        println("  /reconnect             ket noi lai khi mat ket noi");
        println("  /quit                  thoat");
        println("  <noi dung>             gui tin toi ca phong");
    }

    private static boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static void closeQuietly(Socket s) {
        try {
            s.close();
        } catch (IOException ignored) {
        }
    }

    /** Thong ke tin /auto nhan duoc tu mot nguoi gui. */
    private static final class SenderStats {
        int count;
        int lastSeq;
        boolean inOrder = true;
    }
}
