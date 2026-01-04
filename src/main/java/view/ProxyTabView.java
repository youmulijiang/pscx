package view;

import service.dedup.DeduplicationStrategy;
import service.dedup.DeduplicationStrategyFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

/**
 * View component for a single proxy tab.
 * Contains traffic table (left) and configuration panel (right).
 */
public class ProxyTabView extends JPanel {
    // Left panel - Traffic table
    private final TrafficTableModel tableModel = new TrafficTableModel();
    private final JTable trafficTable;

    // Right panel - Controls
    private final JToggleButton toggleButton;
    private final JButton cleanButton;
    private final JComboBox<DeduplicationStrategy> dedupComboBox;

    // Proxy config fields
    private final JTextField proxyHostField = new JTextField("127.0.0.1");
    private final JTextField proxyPortField = new JTextField("8081");
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JTextField timeoutField = new JTextField("30000");
    private final JTextField intervalField = new JTextField("100");

    // Filter text areas (only blacklists)
    private final JTextArea domainBlacklistArea = new JTextArea();
    private final JTextArea suffixBlacklistArea = new JTextArea(
            "js\ncss\njpeg\ngif\njpg\npng\npdf\nrar\nzip\ndocx\ndoc\nsvg\nico\nwoff\nwoff2\nttf\notf");

    // Statistics labels
    private final JLabel successLabel = new JLabel("0");
    private final JLabel failureLabel = new JLabel("0");
    private final JLabel totalLabel = new JLabel("0");

    public ProxyTabView() {
        setLayout(new BorderLayout());

        // Create traffic table
        trafficTable = new JTable(tableModel);
        trafficTable.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        trafficTable.getColumnModel().getColumn(2).setPreferredWidth(300); // URL column

        // Create toggle and clean buttons
        toggleButton = UIBuilder.createToggleButton("Start", "Stop");
        cleanButton = UIBuilder.createButton("Clean", () -> {});

        // Create dedup combo box with all available strategies
        List<DeduplicationStrategy> strategies = DeduplicationStrategyFactory.getAllStrategies();
        dedupComboBox = new JComboBox<>(strategies.toArray(new DeduplicationStrategy[0]));
        dedupComboBox.setSelectedItem(DeduplicationStrategyFactory.getDefaultStrategy());

        // Build the UI
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                createLeftPanel(), createRightPanel());

        // 使用 ComponentListener 延迟设置分隔条位置（组件显示后才能正确计算）
        splitPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                splitPane.setDividerLocation(0.65); // 左边占65%
                splitPane.removeComponentListener(this); // 只执行一次
            }
        });

        // 控制容器 resize 时，左边尽量扩展
        splitPane.setResizeWeight(1); // 左边面板优先拉伸
        add(splitPane, BorderLayout.CENTER);
    }

    private JScrollPane createLeftPanel() {
        return new JScrollPane(trafficTable);
    }

    private JComponent createRightPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Control row: Start, Clean, Dedup Strategy - all in one line with same height
        JPanel controlRow = new JPanel();
        controlRow.setLayout(new BoxLayout(controlRow, BoxLayout.X_AXIS));
        controlRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Set same height (25px) for all components
        Dimension buttonSize = new Dimension(70, 25);
        toggleButton.setPreferredSize(buttonSize);
        toggleButton.setMinimumSize(buttonSize);
        toggleButton.setMaximumSize(buttonSize);

        cleanButton.setPreferredSize(buttonSize);
        cleanButton.setMinimumSize(buttonSize);
        cleanButton.setMaximumSize(buttonSize);

        controlRow.add(toggleButton);
        controlRow.add(Box.createHorizontalStrut(10));
        controlRow.add(cleanButton);
        controlRow.add(Box.createHorizontalStrut(15));

        // Dedup label and combo box
        JLabel dedupLabel = new JLabel("Dedup Strategy:");
        dedupLabel.setPreferredSize(new Dimension(dedupLabel.getPreferredSize().width, 25));
        controlRow.add(dedupLabel);
        controlRow.add(Box.createHorizontalStrut(5));

        dedupComboBox.setPreferredSize(new Dimension(150, 25));
        dedupComboBox.setMaximumSize(new Dimension(200, 25));
        controlRow.add(dedupComboBox);
        controlRow.add(Box.createHorizontalGlue());

        // Set max height for the control row
        controlRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        panel.add(controlRow);
        panel.add(Box.createVerticalStrut(10));

        // Proxy config
        panel.add(createProxyConfigPanel());
        panel.add(Box.createVerticalStrut(10));

        // Domain filter
        panel.add(createDomainFilterPanel());
        panel.add(Box.createVerticalStrut(10));

        // Suffix filter
        panel.add(createSuffixFilterPanel());
        panel.add(Box.createVerticalStrut(10));

        // Statistics
        panel.add(createStatsPanel());


        return panel;
    }

    private JPanel createProxyConfigPanel() {
        JPanel content = new JPanel(new GridLayout(6, 1, 5, 5));
        content.add(UIBuilder.createLabeledField("Proxy Host:", proxyHostField));
        content.add(UIBuilder.createLabeledField("Proxy Port:", proxyPortField));
        content.add(UIBuilder.createLabeledField("Username:", usernameField));
        content.add(UIBuilder.createLabeledField("Password:", passwordField));
        content.add(UIBuilder.createLabeledField("Timeout (ms):", timeoutField));
        content.add(UIBuilder.createLabeledField("Interval (ms):", intervalField));
        return UIBuilder.createTitledPanel("Proxy Configuration", content);
    }

    private JPanel createDomainFilterPanel() {
        JPanel content = new JPanel(new BorderLayout());
        content.add(UIBuilder.createScrollableTextArea(domainBlacklistArea, 3), BorderLayout.CENTER);
        return UIBuilder.createTitledPanel("Domain Blacklist", content);
    }

    private JPanel createSuffixFilterPanel() {
        JPanel content = new JPanel(new BorderLayout());
        content.add(UIBuilder.createScrollableTextArea(suffixBlacklistArea, 3), BorderLayout.CENTER);
        return UIBuilder.createTitledPanel("Suffix Blacklist", content);
    }

    private JPanel createStatsPanel() {
        JPanel content = new JPanel(new GridLayout(1, 3, 10, 0));
        content.add(createStatItem("Success:", successLabel));
        content.add(createStatItem("Failure:", failureLabel));
        content.add(createStatItem("Total:", totalLabel));
        return UIBuilder.createTitledPanel("Statistics", content);
    }

    private JPanel createStatItem(String label, JLabel valueLabel) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panel.add(new JLabel(label));
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD));
        panel.add(valueLabel);
        return panel;
    }

    // Default background colors for editable/non-editable state
    private static final Color DISABLED_BG = new Color(240, 240, 240);
    private Color defaultTextFieldBg;
    private Color defaultTextAreaBg;

    /**
     * Set whether configuration fields are editable.
     * When mirroring is started, all config fields should be disabled with gray background.
     * @param editable true to enable editing, false to disable
     */
    public void setConfigEditable(boolean editable) {
        // Cache default background colors on first call
        if (defaultTextFieldBg == null) {
            defaultTextFieldBg = proxyHostField.getBackground();
            defaultTextAreaBg = domainBlacklistArea.getBackground();
        }

        Color textFieldBg = editable ? defaultTextFieldBg : DISABLED_BG;
        Color textAreaBg = editable ? defaultTextAreaBg : DISABLED_BG;

        // Proxy config fields
        setTextFieldEditable(proxyHostField, editable, textFieldBg);
        setTextFieldEditable(proxyPortField, editable, textFieldBg);
        setTextFieldEditable(usernameField, editable, textFieldBg);
        setTextFieldEditable(passwordField, editable, textFieldBg);
        setTextFieldEditable(timeoutField, editable, textFieldBg);
        setTextFieldEditable(intervalField, editable, textFieldBg);

        // Filter text areas (only blacklists)
        setTextAreaEditable(domainBlacklistArea, editable, textAreaBg);
        setTextAreaEditable(suffixBlacklistArea, editable, textAreaBg);

        // Dedup strategy combo box
        dedupComboBox.setEnabled(editable);
    }

    private void setTextFieldEditable(JTextField field, boolean editable, Color bg) {
        field.setEditable(editable);
        field.setBackground(bg);
    }

    private void setTextAreaEditable(JTextArea area, boolean editable, Color bg) {
        area.setEditable(editable);
        area.setBackground(bg);
    }

    // Getters for controller binding
    public TrafficTableModel getTableModel() { return tableModel; }
    public JToggleButton getToggleButton() { return toggleButton; }
    public JButton getCleanButton() { return cleanButton; }
    public JComboBox<DeduplicationStrategy> getDedupComboBox() { return dedupComboBox; }
    public JTextField getProxyHostField() { return proxyHostField; }
    public JTextField getProxyPortField() { return proxyPortField; }
    public JTextField getUsernameField() { return usernameField; }
    public JPasswordField getPasswordField() { return passwordField; }
    public JTextField getTimeoutField() { return timeoutField; }
    public JTextField getIntervalField() { return intervalField; }
    public JTextArea getDomainBlacklistArea() { return domainBlacklistArea; }
    public JTextArea getSuffixBlacklistArea() { return suffixBlacklistArea; }
    public JLabel getSuccessLabel() { return successLabel; }
    public JLabel getFailureLabel() { return failureLabel; }
    public JLabel getTotalLabel() { return totalLabel; }
}

