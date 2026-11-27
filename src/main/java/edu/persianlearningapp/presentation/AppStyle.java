package edu.persianlearningapp.presentation;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JTextArea;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Container;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import javax.swing.JComponent;
import javax.swing.ListCellRenderer;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JTextArea;
public final class AppStyle {
    private static final Color BACKGROUND = new Color(250, 246, 239);
    private static final Color SURFACE = new Color(255, 253, 248);
    private static final Color TEXT_COLOR = new Color(67, 47, 35);
    private static final Color PRIMARY = new Color(112, 76, 52);
    private static final Color SELECTION = new Color(237, 221, 200);
    private static final Color BORDER_COLOR = new Color(204, 182, 158);
    private static final Color DISABLED_BACKGROUND = new Color(226, 216, 203);
    private static final Color DISABLED_TEXT = new Color(115, 103, 90);
    private static final Font TEXT_FONT = new Font("Dialog", Font.PLAIN, 28);
    private static final Font BUTTON_FONT = new Font("Dialog", Font.PLAIN, 26);
    private static final Font HEADING_FONT = new Font("Dialog", Font.BOLD, 32);
    private static final Font TABLE_HEADER_FONT = new Font("Dialog", Font.BOLD, 26);
    private static final String HEADING_PROPERTY = "appStyle.heading";
    private static final String BUTTON_LISTENER_PROPERTY = "appStyle.buttonListener";
    private static final String COMBO_RENDERER_PROPERTY = "appStyle.comboRenderer";
    private AppStyle() {
    }
    public static void apply(Component component) {
        styleComponent(component);
        if (component instanceof Container) {
            Container container = (Container) component;
            for (Component child : container.getComponents()) {
                apply(child);
            }
        }
        component.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
    }
    public static void heading(JLabel label) {
        label.putClientProperty(HEADING_PROPERTY, Boolean.TRUE);
        styleLabel(label);
    }
    private static void styleComponent(Component component) {
        if (component instanceof JPanel) {
            component.setBackground(BACKGROUND);
        } else if (component instanceof JLabel) {
            styleLabel((JLabel) component);
        } else if (component instanceof JCheckBox || component instanceof JRadioButton) {
            styleChoice((AbstractButton) component);
        } else if (component instanceof JButton) {
            styleButton((JButton) component);
        } else if (component instanceof JTextComponent) {
            styleTextField((JTextComponent) component);
        } else if (component instanceof JComboBox<?>) {
            styleComboBox((JComboBox<?>) component);
        } else if (component instanceof JTableHeader) {
            styleTableHeader((JTableHeader) component);
        } else if (component instanceof JTable) {
            styleTable((JTable) component);
        } else if (component instanceof JList<?>) {
            styleList((JList<?>) component);
        } else if (component instanceof JScrollPane) {
            styleScrollPane((JScrollPane) component);
        } else if (component instanceof JViewport) {
            component.setBackground(SURFACE);
        } else if (component instanceof JTabbedPane) {
            component.setFont(BUTTON_FONT);
            component.setBackground(BACKGROUND);
            component.setForeground(TEXT_COLOR);
        }
    }
    private static void styleLabel(JLabel label) {
        boolean isHeading = Boolean.TRUE.equals(label.getClientProperty(HEADING_PROPERTY));
        label.setFont(isHeading ? HEADING_FONT : TEXT_FONT);
        label.setForeground(TEXT_COLOR);
    }
    private static void styleButton(JButton button) {
        button.setFont(BUTTON_FONT);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setMargin(new Insets(6, 16, 6, 16));
        updateButtonColors(button);
        if (!Boolean.TRUE.equals(button.getClientProperty(BUTTON_LISTENER_PROPERTY))) {
            button.addPropertyChangeListener("enabled", event -> updateButtonColors(button));
            button.putClientProperty(BUTTON_LISTENER_PROPERTY, Boolean.TRUE);
        }
    }
    private static void updateButtonColors(JButton button) {
        if (button.isEnabled()) {
            button.setBackground(PRIMARY);
            button.setForeground(SURFACE);
        } else {
            button.setBackground(DISABLED_BACKGROUND);
            button.setForeground(DISABLED_TEXT);
        }
        button.repaint();
    }
    private static void styleChoice(AbstractButton button) {
        button.setFont(TEXT_FONT);
        button.setBackground(BACKGROUND);
        button.setForeground(TEXT_COLOR);
    }
    private static void styleTextField(JTextComponent field) {
        field.setFont(TEXT_FONT);
        field.setBackground(SURFACE);
        field.setForeground(TEXT_COLOR);
        field.setCaretColor(PRIMARY);
        field.setSelectionColor(SELECTION);
        field.setSelectedTextColor(TEXT_COLOR);
        field.setMargin(new Insets(6, 8, 6, 8));
    }
    private static <T> void styleComboBox(JComboBox<T> comboBox) {
        comboBox.setFont(TEXT_FONT);
        comboBox.setBackground(BACKGROUND);
        comboBox.setForeground(TEXT_COLOR);
        if (Boolean.TRUE.equals(comboBox.getClientProperty(COMBO_RENDERER_PROPERTY))) {
            return;
        }
        final ListCellRenderer<? super T> originalRenderer = comboBox.getRenderer();
        comboBox.setRenderer(new ListCellRenderer<T>() {
            @Override
            public Component getListCellRendererComponent(JList<? extends T> list, T value, int index, boolean selected, boolean focused) {
                list.setBackground(BACKGROUND);
                list.setForeground(TEXT_COLOR);
                list.setSelectionBackground(PRIMARY);
                list.setSelectionForeground(SURFACE);
                Component cell = originalRenderer.getListCellRendererComponent(list, value, index, selected, focused);
                cell.setFont(TEXT_FONT);
                cell.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                if (selected && index >= 0) {
                    cell.setBackground(PRIMARY);
                    cell.setForeground(SURFACE);
                } else {
                    cell.setBackground(BACKGROUND);
                    cell.setForeground(TEXT_COLOR);
                }
                if (cell instanceof JComponent) {
                    ((JComponent) cell).setOpaque(true);
                }
                return cell;
            }
        });
        comboBox.putClientProperty(COMBO_RENDERER_PROPERTY, Boolean.TRUE);
    }
    private static void styleTable(JTable table) {
        table.setFont(TEXT_FONT);
        table.setBackground(SURFACE);
        table.setForeground(TEXT_COLOR);
        table.setSelectionBackground(SELECTION);
        table.setSelectionForeground(TEXT_COLOR);
        table.setGridColor(BORDER_COLOR);
        table.setRowHeight(Math.max(table.getRowHeight(), table.getFontMetrics(TEXT_FONT).getHeight() + 12));
        if (table.getTableHeader() != null) {
            styleTableHeader(table.getTableHeader());
        }
    }
    private static void styleTableHeader(JTableHeader header) {
        header.setFont(TABLE_HEADER_FONT);
        header.setBackground(PRIMARY);
        header.setForeground(SURFACE);
    }
    private static void styleList(JList<?> list) {
        list.setFont(TEXT_FONT);
        list.setBackground(SURFACE);
        list.setForeground(TEXT_COLOR);
        list.setSelectionBackground(SELECTION);
        list.setSelectionForeground(TEXT_COLOR);
    }
    private static void styleScrollPane(JScrollPane scrollPane) {
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_COLOR));
        scrollPane.getViewport().setBackground(SURFACE);
    }
    public static void styleReadingText(JTextArea area) {
        area.setFont(area.getFont().deriveFont(22f));
    }

    public static void styleDialogButton(JButton button) {
        button.setFont(button.getFont().deriveFont(22f));
        button.setMargin(new Insets(8, 18, 8, 18));
    }
}