package view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Main view containing the tabbed pane for multiple proxy configurations.
 */
public class MainView extends JPanel {
    private final JTabbedPane tabbedPane;
    private int tabCounter = 0;
    private boolean isAddingTab = false; // Prevent recursive tab creation

    private Consumer<Integer> onTabAdded;
    private IntConsumer onTabClosed;
    private Runnable onAddTabRequested; // Callback when user requests to add a new tab

    public MainView() {
        setLayout(new BorderLayout());

        tabbedPane = new JTabbedPane();

        // Add "+" tab at the end for creating new tabs
        addPlusTab();

        add(tabbedPane, BorderLayout.CENTER);
    }

    /**
     * Add the "+" button as a tab at the end.
     */
    private void addPlusTab() {
        // Add an empty placeholder panel for the "+" tab
        JPanel placeholder = new JPanel();
        tabbedPane.addTab("+", placeholder);

        // Create "+" button as tab header
        JButton addButton = new JButton("+");
        addButton.setMargin(new Insets(0, 4, 0, 4));
        addButton.setBorderPainted(false);
        addButton.setContentAreaFilled(false);
        addButton.setFocusPainted(false);
        addButton.setToolTipText("Add new proxy tab");
        addButton.addActionListener(e -> requestAddNewTab());

        int plusIndex = tabbedPane.indexOfComponent(placeholder);
        tabbedPane.setTabComponentAt(plusIndex, addButton);

        // Prevent selecting the "+" tab - switch to add new tab instead
        tabbedPane.addChangeListener(e -> {
            if (isAddingTab) return; // Prevent recursive calls

            int selectedIndex = tabbedPane.getSelectedIndex();
            int plusTabIndex = tabbedPane.getTabCount() - 1;
            if (selectedIndex == plusTabIndex && tabbedPane.getTabCount() > 1) {
                // User clicked on "+", request new tab creation
                requestAddNewTab();
            }
        });
    }

    /**
     * Request to add a new tab. This delegates to the controller via callback.
     */
    private void requestAddNewTab() {
        if (onAddTabRequested != null) {
            onAddTabRequested.run();
        }
    }

    /**
     * Add a new proxy tab (inserted before the "+" tab).
     */
    public ProxyTabView addNewTab() {
        if (isAddingTab) return null; // Prevent recursive calls

        isAddingTab = true;
        try {
            tabCounter++;
            String tabName = "Proxy " + tabCounter;

            ProxyTabView tabView = new ProxyTabView();

            // Insert before the "+" tab (which is always at the end)
            int insertIndex = tabbedPane.getTabCount() - 1;
            tabbedPane.insertTab(tabName, null, tabView, null, insertIndex);

            // Add close button to tab header
            tabbedPane.setTabComponentAt(insertIndex, createTabHeader(tabName, tabView));
            tabbedPane.setSelectedIndex(insertIndex);

            if (onTabAdded != null) {
                onTabAdded.accept(insertIndex);
            }

            return tabView;
        } finally {
            isAddingTab = false;
        }
    }

    /**
     * Create tab header with close button, double-click and right-click rename support.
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

        // Add mouse listener for right-click rename and tab switching
        MouseAdapter tabMouseAdapter = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // Single click to switch tab
                if (SwingUtilities.isLeftMouseButton(e)) {
                    int index = tabbedPane.indexOfComponent(tabView);
                    if (index >= 0) {
                        tabbedPane.setSelectedIndex(index);
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                // Switch tab on mouse press for more responsive feel
                if (SwingUtilities.isLeftMouseButton(e)) {
                    int index = tabbedPane.indexOfComponent(tabView);
                    if (index >= 0) {
                        tabbedPane.setSelectedIndex(index);
                    }
                }
                showPopupIfNeeded(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                showPopupIfNeeded(e);
            }

            private void showPopupIfNeeded(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    showRenamePopup(e.getComponent(), e.getX(), e.getY(), titleLabel);
                }
            }
        };

        titleLabel.addMouseListener(tabMouseAdapter);
        header.addMouseListener(tabMouseAdapter);

        header.add(titleLabel);
        header.add(closeButton);
        return header;
    }

    /**
     * Show rename popup menu.
     */
    private void showRenamePopup(Component invoker, int x, int y, JLabel titleLabel) {
        JPopupMenu popup = new JPopupMenu();
        JMenuItem renameItem = new JMenuItem("Rename");
        renameItem.addActionListener(e -> showRenameDialog(titleLabel));
        popup.add(renameItem);
        popup.show(invoker, x, y);
    }

    /**
     * Show rename dialog.
     */
    private void showRenameDialog(JLabel titleLabel) {
        String currentName = titleLabel.getText();
        String newName = JOptionPane.showInputDialog(
                this,
                "Enter new tab name:",
                currentName
        );
        if (newName != null && !newName.trim().isEmpty()) {
            titleLabel.setText(newName.trim());
        }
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

    public void setOnAddTabRequested(Runnable callback) {
        this.onAddTabRequested = callback;
    }

    public int getTabCount() {
        return tabbedPane.getTabCount();
    }

    public ProxyTabView getTabAt(int index) {
        Component comp = tabbedPane.getComponentAt(index);
        return comp instanceof ProxyTabView ? (ProxyTabView) comp : null;
    }

    /**
     * Get the name of a tab at the specified index.
     * The name is stored in the JLabel within the tab header.
     * @param index Tab index
     * @return Tab name, or null if not found
     */
    public String getTabName(int index) {
        if (index < 0 || index >= tabbedPane.getTabCount()) {
            return null;
        }

        Component tabComponent = tabbedPane.getTabComponentAt(index);
        if (tabComponent instanceof JPanel) {
            JPanel header = (JPanel) tabComponent;
            for (Component comp : header.getComponents()) {
                if (comp instanceof JLabel) {
                    return ((JLabel) comp).getText();
                }
            }
        }

        // Fallback to tab title
        return tabbedPane.getTitleAt(index);
    }
}

