/** Application logic: commands and the meaning of Arduino replies. */
public class Protocol {
    public static final String ARM = "ARM";
    public static final String DISARM = "DISARM";
    public static final String TEST = "TEST";

    public static boolean isState(String line) {
        return line.matches("STATE:(DISARMED|ARMED|ALARM)");
    }

    public static boolean isMotion(String line) {
        return line.matches("MOTION:[01]");
    }
}
