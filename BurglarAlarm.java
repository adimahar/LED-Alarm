import java.awt.*;
import javax.swing.*;

/** GUI layer. */
public class BurglarAlarm {
    private final SerialConnection serial = new SerialConnection();
    private final JComboBox<String> ports = new JComboBox<>();
    private final JButton refresh = new JButton("Refresh");
    private final JButton connect = new JButton("Connect");
    private final JButton arm = new JButton("ARM");
    private final JButton disarm = new JButton("DISARM");
    private final JButton test = new JButton("Test LED");
    private final JLabel state = new JLabel("State: -", SwingConstants.CENTER);
    private final JLabel motion = new JLabel("Motion: -", SwingConstants.CENTER);
    private final JTextArea log = new JTextArea(10, 30);
    private boolean connected = false;
    private int session = 0;
    private long lastMessage;

    // If nothing arrives for 4 seconds: wrong port or unplugged cable
    private final Timer watchdog = new Timer(1000, e -> {
        if (System.currentTimeMillis() - lastMessage > 4000) {
            disconnect("No data. Check the port and cable, then reconnect.");
        }
    });

    private void createWindow() {
        refresh.addActionListener(e -> refreshPorts());
        connect.addActionListener(e -> {
            if (connected) disconnect("Disconnected");
            else connect();
        });
        arm.addActionListener(e -> send(Protocol.ARM));
        disarm.addActionListener(e -> send(Protocol.DISARM));
        test.addActionListener(e -> send(Protocol.TEST));

        JPanel top = new JPanel();
        top.add(ports);
        top.add(refresh);
        top.add(connect);
        JPanel controls = new JPanel();
        for (JButton b : new JButton[]{arm, disarm, test}) controls.add(b);
        JPanel north = new JPanel(new GridLayout(0, 1));
        north.add(top);
        north.add(controls);
        north.add(state);
        north.add(motion);
        log.setEditable(false);

        JFrame frame = new JFrame("Burglar Alarm");
        frame.add(north, BorderLayout.NORTH);
        frame.add(new JScrollPane(log), BorderLayout.CENTER);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        refreshPorts();
        setButtons(false);
        frame.setVisible(true);
    }

    private void refreshPorts() {
        ports.removeAllItems();
        for (String name : SerialConnection.portNames()) ports.addItem(name);
    }

    private void connect() {
        String name = (String) ports.getSelectedItem();
        int current = ++session;
        if (name == null || !serial.open(name,
                line -> SwingUtilities.invokeLater(() -> receive(current, line)))) {
            write("Cannot open port. Close other serial programs and press Refresh.");
            return;
        }
        connected = true;
        connect.setText("Disconnect");
        ports.setEnabled(false);
        refresh.setEnabled(false);
        lastMessage = System.currentTimeMillis();
        watchdog.start();
        write("Connected to " + name + ", waiting for Arduino...");
    }

    private void disconnect(String reason) {
        connected = false;
        session++;
        watchdog.stop();
        serial.close();
        connect.setText("Connect");
        ports.setEnabled(true);
        refresh.setEnabled(true);
        setButtons(false);
        state.setText("State: -");
        state.setForeground(Color.BLACK);
        motion.setText("Motion: -");
        write(reason);
    }

    private void receive(int from, String line) {
        if (from != session) return;
        if (Protocol.isState(line)) {
            String text = "State: " + line.substring(6);
            if (line.endsWith(":ALARM") && !text.equals(state.getText())) write("ALARM! Motion detected.");
            state.setText(text);
            state.setForeground(line.endsWith(":ALARM") ? Color.RED : Color.BLACK);
        } else if (Protocol.isMotion(line)) {
            motion.setText(line.endsWith("1") ? "Motion: YES" : "Motion: no");
        } else if (line.equals("READY") || line.startsWith("OK ") || line.startsWith("ERR ")) {
            write("Arduino: " + line);
        } else {
            write("Invalid message ignored: " + line);
            return;
        }
        lastMessage = System.currentTimeMillis();
        setButtons(true);
    }

    private void send(String command) {
        write("Sent: " + command);
        if (!serial.send(command)) disconnect("Send failed. Check the USB cable.");
    }

    private void write(String text) {
        log.append(text + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    private void setButtons(boolean enabled) {
        for (JButton b : new JButton[]{arm, disarm, test}) b.setEnabled(enabled);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BurglarAlarm().createWindow());
    }
}
