package chat.common;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/** Tham so dung chung cua nhom 02 - BT03 (chat nhieu phong). */
public final class AppConfig {

    public static final String GROUP_CODE = "02";
    public static final String APP_NAME = "ChatServer";

    /** Dòng chào server: [G02] ChatServer */
    public static final String BANNER = "[G" + GROUP_CODE + "] " + APP_NAME;

    public static final int TCP_PORT = 7002;
    public static final int UDP_PORT = 8002;

    public static final Charset CHARSET = StandardCharsets.UTF_8;

    /** Timeout khi client ket noi TCP (ms). */
    public static final int CONNECT_TIMEOUT_MS = 5000;

    /** Gioi han thanh vien moi phong. */
    public static final int MAX_MEMBERS_PER_ROOM = 10;

    /** So tin nhan gan nhat duoc luu lai khi co nguoi vao phong. */
    public static final int HISTORY_SIZE = 10;

    /** Tham so cho lenh /auto. */
    public static final int AUTO_MESSAGE_COUNT = 20;
    public static final long AUTO_DELAY_MS = 50;

    public static final String DEMO_ROOM = "lop";

    /** Goi UDP broadcast de tim server. */
    public static final String UDP_DISCOVERY_MAGIC = "WHERE_IS_CHAT_G" + GROUP_CODE;

    /** Goi tra loi cua server: HERE_IS_CHAT_G<ma nhom> <cong TCP>. */
    public static final String UDP_DISCOVERY_REPLY = "HERE_IS_CHAT_G" + GROUP_CODE;

    /**
     * SAFE_MODE = true (mac dinh): bat dong bo, khong cho phep sai.
     * Chay voi false: java -Dsafe.mode=false ...
     */
    public static final boolean SAFE_MODE =
            !"false".equalsIgnoreCase(System.getProperty("safe.mode", "true"));

    private AppConfig() {
    }
}
