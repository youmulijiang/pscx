package view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;

/**
 * Builder utility for creating Swing components.
 * Uses Builder pattern for fluent component construction.
 */
public class UIBuilder {

    /**
     * Create a labeled component panel.
     */
    public static JPanel createLabeledField(String label, JComponent component) {
        JPanel panel = new JPanel(new BorderLayout(5, 0));
        JLabel jLabel = new JLabel(label);
        jLabel.setPreferredSize(new Dimension(100, 25));
        panel.add(jLabel, BorderLayout.WEST);
        panel.add(component, BorderLayout.CENTER);
        return panel;
    }

    /**
     * Create a titled panel with border.
     */
    public static JPanel createTitledPanel(String title, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(), title,
                TitledBorder.LEFT, TitledBorder.TOP));
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    /**
     * Create a text area with scroll pane.
     */
    public static JScrollPane createScrollableTextArea(JTextArea textArea, int rows) {
        textArea.setRows(rows);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        return new JScrollPane(textArea);
    }

    /**
     * Create a button with action.
     */
    public static JButton createButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        return button;
    }

    /**
     * Create a toggle button.
     */
    public static JToggleButton createToggleButton(String offText, String onText) {
        JToggleButton button = new JToggleButton(offText);
        button.addItemListener(e -> {
            button.setText(button.isSelected() ? onText : offText);
        });
        return button;
    }

    /**
     * Create a vertical box layout panel.
     */
    public static JPanel createVerticalPanel(int gap, JComponent... components) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (int i = 0; i < components.length; i++) {
            panel.add(components[i]);
            if (i < components.length - 1) {
                panel.add(Box.createVerticalStrut(gap));
            }
        }
        return panel;
    }

    /**
     * Create a horizontal box layout panel.
     */
    public static JPanel createHorizontalPanel(int gap, JComponent... components) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        for (int i = 0; i < components.length; i++) {
            panel.add(components[i]);
            if (i < components.length - 1) {
                panel.add(Box.createHorizontalStrut(gap));
            }
        }
        return panel;
    }
}

