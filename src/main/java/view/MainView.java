package view;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Main view containing the tabbed pane for multiple proxy configurations.
 */
public class MainView extends JPanel {
    private final JTabbedPane tabbedPane;
    private int tabCounter = 0;
    
    private Consumer<Integer> onTabAdded;
    private IntConsumer onTabClosed;

    public MainView() {
        setLayout(new BorderLayout());
        
        tabbedPane = new JTabbedPane();
        
        // Add "+" button for creating new tabs
        JButton addTabButton = new JButton("+");
        addTabButton.setToolTipText("Add new proxy tab");
        addTabButton.addActionListener(e -> addNewTab());
        
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(addTabButton);
        
        add(topPanel, BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);
    }

    /**
     * Add a new proxy tab.
     */
    public ProxyTabView addNewTab() {
        tabCounter++;
        String tabName = "Proxy " + tabCounter;
        
        ProxyTabView tabView = new ProxyTabView();
        tabbedPane.addTab(tabName, tabView);
        
        // Add close button to tab
        int index = tabbedPane.indexOfComponent(tabView);
        tabbedPane.setTabComponentAt(index, createTabHeader(tabName, tabView));
        tabbedPane.setSelectedComponent(tabView);
        
        if (onTabAdded != null) {
            onTabAdded.accept(index);
        }
        
        return tabView;
    }

    /**
     * Create tab header with close button.
     */
    private JPanel createTabHeader(String title, ProxyTabView tabView) {
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        header.setOpaque(false);
        
        JLabel titleLabel = new JLabel(title);
        JButton closeButton = new JButton("×");
        closeButton.setMargin(new Insets(0, 4, 0, 4));
        closeButton.setFont(closeButton.getFont().deriveFont(Font.BOLD));
        closeButton.setBorderPainted(false);
        closeButton.setContentAreaFilled(false);
        closeButton.setFocusPainted(false);
        closeButton.setToolTipText("Close this tab");
        
        closeButton.addActionListener(e -> {
            int index = tabbedPane.indexOfComponent(tabView);
            if (index >= 0) {
                if (onTabClosed != null) {
                    onTabClosed.accept(index);
                }
                tabbedPane.removeTabAt(index);
            }
        });
        
        header.add(titleLabel);
        header.add(closeButton);
        return header;
    }

    public JTabbedPane getTabbedPane() {
        return tabbedPane;
    }

    public void setOnTabAdded(Consumer<Integer> callback) {
        this.onTabAdded = callback;
    }

    public void setOnTabClosed(IntConsumer callback) {
        this.onTabClosed = callback;
    }

    public int getTabCount() {
        return tabbedPane.getTabCount();
    }

    public ProxyTabView getTabAt(int index) {
        Component comp = tabbedPane.getComponentAt(index);
        return comp instanceof ProxyTabView ? (ProxyTabView) comp : null;
    }
}

