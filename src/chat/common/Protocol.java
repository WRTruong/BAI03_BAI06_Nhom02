package chat.common;

/** Hang so giao thuc van ban (moi lenh la mot dong, UTF-8). */
public final class Protocol {

    // Phan hoi / thong bao
    public static final String OK = "OK";
    public static final String ERR = "ERR";
    public static final String BYE = "BYE";
    public static final String ROOMS_PREFIX = "ROOMS";

    // Lenh client -> server
    public static final String NICK = "/nick";
    public static final String ROOMS = "/rooms";
    public static final String JOIN = "/join";
    public static final String LEAVE = "/leave";
    public static final String QUIT = "/quit";
    public static final String WHO = "/who";
    public static final String WHOIS = "/whois";
    public static final String PM = "/pm";
    public static final String AUTO = "/auto";

    /**
     * Tach lenh va phan con lai.
     * Vi du: "/join lop" -> ["/join", "lop"].
     */
    public static String[] splitCommand(String line) {
        String s = line.trim();
        int i = s.indexOf(' ');
        if (i < 0) {
            return new String[]{s, ""};
        }
        return new String[]{s.substring(0, i), s.substring(i + 1).trim()};
    }

    private Protocol() {
    }
}
