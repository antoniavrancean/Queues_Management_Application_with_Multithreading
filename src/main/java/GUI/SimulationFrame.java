package GUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class SimulationFrame extends JFrame {
    // --- Setup panel fields ---
    private JTextField tfClients, tfQueues, tfTimeLimit;
    private JTextField tfMinArrival, tfMaxArrival;
    private JTextField tfMinService, tfMaxService;
    private JComboBox<String> cbStrategy;
    private JButton btnStart;

    // --- Simulation panel ---
    private JLabel lblCurrentTime;
    private JTextArea taWaiting;
    private JPanel queuesPanel;
    private List<JTextArea> queueAreas;

    // --- Results panel ---
    private JLabel lblAvgWaiting, lblAvgService, lblPeakHour;

    // --- Log panel ---
    private JTextArea taLog;

    // Callback to start simulation
    private Runnable onStart;

    public SimulationFrame() {
        setTitle("Queue Management Simulation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        JPanel main = new JPanel(new BorderLayout(8, 8));
        main.setBorder(new EmptyBorder(10, 10, 10, 10));
        add(main);

        main.add(buildSetupPanel(), BorderLayout.NORTH);

        JSplitPane center = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildSimPanel(), buildLogPanel());
        center.setDividerLocation(550);
        center.setResizeWeight(0.6);
        main.add(center, BorderLayout.CENTER);

        main.add(buildResultsPanel(), BorderLayout.SOUTH);

        queueAreas = new ArrayList<>();
    }

    private JPanel buildSetupPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Simulation Setup",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), new Color(60, 100, 180)));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(3, 6, 3, 6);
        g.anchor = GridBagConstraints.WEST;

        String[] labels = {"Clients (N):", "Queues (Q):", "Time limit:",
                "Min arrival:", "Max arrival:", "Min service:", "Max service:"};
        String[] defaults = {"4", "2", "60", "2", "30", "2", "4"};
        JTextField[] fields = new JTextField[7];

        for (int i = 0; i < labels.length; i++) {
            g.gridx = (i < 4) ? 0 : 4;
            g.gridy = (i < 4) ? i : i - 4;
            p.add(new JLabel(labels[i]), g);
            g.gridx++;
            fields[i] = new JTextField(defaults[i], 5);
            p.add(fields[i], g);
        }

        tfClients    = fields[0];
        tfQueues     = fields[1];
        tfTimeLimit  = fields[2];
        tfMinArrival = fields[3];
        tfMaxArrival = fields[4];
        tfMinService = fields[5];
        tfMaxService = fields[6];

        g.gridx = 8; g.gridy = 0;
        p.add(new JLabel("Strategy:"), g);
        g.gridx++;
        cbStrategy = new JComboBox<>(new String[]{"Shortest Time", "Shortest Queue"});
        p.add(cbStrategy, g);

        g.gridx = 8; g.gridy = 2;
        g.gridwidth = 2;
        btnStart = new JButton("▶  Start Simulation");
        btnStart.setBackground(new Color(60, 130, 60));
        btnStart.setForeground(Color.WHITE);
        btnStart.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnStart.addActionListener(e -> {
            if (onStart != null) {
                btnStart.setEnabled(false);
                new Thread(onStart).start();
            }
        });
        p.add(btnStart, g);

        return p;
    }

    private JPanel buildSimPanel() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Live Simulation",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), new Color(60, 100, 180)));

        // Current time
        lblCurrentTime = new JLabel("Time: -");
        lblCurrentTime.setFont(new Font("Monospaced", Font.BOLD, 14));
        lblCurrentTime.setBorder(new EmptyBorder(4, 6, 4, 6));

        // Waiting clients
        JPanel waitPanel = new JPanel(new BorderLayout());
        waitPanel.setBorder(BorderFactory.createTitledBorder("Waiting clients"));
        taWaiting = new JTextArea(2, 30);
        taWaiting.setEditable(false);
        taWaiting.setFont(new Font("Monospaced", Font.PLAIN, 11));
        taWaiting.setLineWrap(true);
        waitPanel.add(new JScrollPane(taWaiting));

        // Queues panel (will be rebuilt when simulation starts)
        queuesPanel = new JPanel();
        queuesPanel.setLayout(new BoxLayout(queuesPanel, BoxLayout.Y_AXIS));
        queuesPanel.setBorder(BorderFactory.createTitledBorder("Queues"));

        JPanel top = new JPanel(new BorderLayout());
        top.add(lblCurrentTime, BorderLayout.WEST);
        top.add(waitPanel, BorderLayout.CENTER);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(queuesPanel), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildLogPanel() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Event Log",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), new Color(60, 100, 180)));
        taLog = new JTextArea();
        taLog.setEditable(false);
        taLog.setFont(new Font("Monospaced", Font.PLAIN, 11));
        p.add(new JScrollPane(taLog));
        return p;
    }

    private JPanel buildResultsPanel() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 4));
        p.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), "Results",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("SansSerif", Font.BOLD, 12), new Color(60, 100, 180)));
        lblAvgWaiting = new JLabel("Average waiting time: -");
        lblAvgService  = new JLabel("Average service time: -");
        lblPeakHour    = new JLabel("Peak hour: -");
        for (JLabel l : new JLabel[]{lblAvgWaiting, lblAvgService, lblPeakHour}) {
            l.setFont(new Font("SansSerif", Font.BOLD, 12));
            p.add(l);
        }
        return p;
    }

    // ---- Public API called by SimulationManager ----

    public void initQueues(int numQueues) {
        SwingUtilities.invokeLater(() -> {
            queuesPanel.removeAll();
            queueAreas.clear();
            for (int i = 0; i < numQueues; i++) {
                JPanel qp = new JPanel(new BorderLayout());
                qp.setBorder(BorderFactory.createTitledBorder("Queue " + (i + 1)));
                qp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
                JTextArea ta = new JTextArea(2, 30);
                ta.setEditable(false);
                ta.setFont(new Font("Monospaced", Font.PLAIN, 11));
                ta.setText("closed");
                qp.add(new JScrollPane(ta));
                queuesPanel.add(qp);
                queueAreas.add(ta);
            }
            queuesPanel.revalidate();
            queuesPanel.repaint();
        });
    }

    public void updateTime(int t) {
        SwingUtilities.invokeLater(() -> lblCurrentTime.setText("Time: " + t));
    }

    public void updateWaiting(String text) {
        SwingUtilities.invokeLater(() -> taWaiting.setText(text));
    }

    public void updateQueue(int index, String text) {
        SwingUtilities.invokeLater(() -> {
            if (index < queueAreas.size()) queueAreas.get(index).setText(text);
        });
    }

    public void appendLog(String text) {
        SwingUtilities.invokeLater(() -> {
            taLog.append(text);
            taLog.setCaretPosition(taLog.getDocument().getLength());
        });
    }

    public void showResults(double avgWaiting, double avgService, int peakHour) {
        SwingUtilities.invokeLater(() -> {
            lblAvgWaiting.setText(String.format("Average waiting time: %.2f", avgWaiting));
            lblAvgService.setText(String.format("Average service time: %.2f", avgService));
            lblPeakHour.setText("Peak hour: " + peakHour);
            btnStart.setEnabled(true);
        });
    }

    // ---- Getters for setup values ----

    public int getNumClients() { return parseInt(tfClients, 4); }
    public int getNumQueues()  { return parseInt(tfQueues, 2); }
    public int getTimeLimit()  { return parseInt(tfTimeLimit, 60); }
    public int getMinArrival() { return parseInt(tfMinArrival, 2); }
    public int getMaxArrival() { return parseInt(tfMaxArrival, 30); }
    public int getMinService() { return parseInt(tfMinService, 2); }
    public int getMaxService() { return parseInt(tfMaxService, 4); }
    public boolean isShortestTime() { return cbStrategy.getSelectedIndex() == 0; }

    public void setOnStart(Runnable r) { this.onStart = r; }

    private int parseInt(JTextField tf, int fallback) {
        try { return Integer.parseInt(tf.getText().trim()); }
        catch (NumberFormatException e) { return fallback; }
    }
}
