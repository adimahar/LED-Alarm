import com.fazecast.jSerialComm.SerialPort;
import java.util.Scanner;
import java.util.function.Consumer;

/** Serial layer: opens, reads, writes and closes the COM port. */
public class SerialConnection {
    private SerialPort port;

    public static String[] portNames() {
        SerialPort[] all = SerialPort.getCommPorts();
        String[] names = new String[all.length];
        for (int i = 0; i < all.length; i++) names[i] = all[i].getSystemPortName();
        return names;
    }

    public boolean open(String name, Consumer<String> onLine) {
        SerialPort opened = SerialPort.getCommPort(name);
        opened.setBaudRate(9600);
        opened.setComPortTimeouts(SerialPort.TIMEOUT_SCANNER, 0, 0);
        if (!opened.openPort()) return false;
        port = opened;
        Thread reader = new Thread(() -> {
            try (Scanner in = new Scanner(opened.getInputStream())) {
                while (in.hasNextLine()) onLine.accept(in.nextLine().trim());
            }
        });
        reader.setDaemon(true);
        reader.start();
        return true;
    }

    public boolean send(String command) {
        if (port == null) return false;
        byte[] data = (command + "\n").getBytes();
        return port.writeBytes(data, data.length) == data.length;
    }

    public void close() {
        if (port != null) port.closePort();
        port = null;
    }
}
