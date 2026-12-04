package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

final class WelcomeRolePanel extends JPanel {
    private static final long serialVersionUID = 1L;

    WelcomeRolePanel(Runnable openLearner, Runnable openAdmin) {
        super(new GridBagLayout());
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(AppStyle.BORDER_COLOR),
                        BorderFactory.createEmptyBorder(24, 28, 24, 28))));

        JPanel content = new JPanel(new BorderLayout(0, 18));
        JPanel board = new JPanel(new GridLayout(0, 1, 0, 6));
        JLabel title = centered("فارسی سیکھنے کی ایپ میں خوش آمدید");
        JLabel subtitle = centered("فارسی پڑھیں، نئے الفاظ سیکھیں اور مشقیں کریں۔");
        JLabel instruction = centered("شروع کرنے کے لیے اپنا کردار منتخب کریں۔");
        AppStyle.heading(title);
        board.add(title);
        board.add(subtitle);
        board.add(instruction);
        content.add(board, BorderLayout.NORTH);

        JPanel roles = new JPanel(new GridLayout(1, 2, 16, 0));
        JPanel learner = roleCard("سیکھنے والا", "ابواب پڑھیں، لغت دیکھیں",
                "اور مشقیں حل کریں۔", "سیکھنا شروع کریں", openLearner);
        JPanel admin = roleCard("منتظم", "ابواب، مواد اور مشقوں کا",
                "انتظام کریں۔", "انتظامی حصہ کھولیں", openAdmin);
        roles.add(learner);
        roles.add(admin);
        content.add(roles, BorderLayout.CENTER);

        GridBagConstraints position = new GridBagConstraints();
        position.weightx = 1;
        position.fill = GridBagConstraints.HORIZONTAL;
        add(content, position);

        AppStyle.apply(this);
        title.setFont(title.getFont().deriveFont(36f));
        subtitle.setFont(subtitle.getFont().deriveFont(23f));
        instruction.setFont(instruction.getFont().deriveFont(Font.BOLD, 20f));
        board.setBackground(AppStyle.SELECTION);
        board.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, AppStyle.PRIMARY),
                BorderFactory.createEmptyBorder(18, 12, 18, 12)));
        learner.setBackground(AppStyle.SURFACE);
        admin.setBackground(AppStyle.SURFACE);
    }

    private JPanel roleCard(String role, String firstLine, String secondLine,
            String action, Runnable open) {
        JPanel card = new JPanel(new BorderLayout(0, 16));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppStyle.BORDER_COLOR),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)));
        JPanel details = new JPanel(new GridLayout(0, 1, 0, 4));
        details.setOpaque(false);
        JLabel title = centered(role);
        AppStyle.heading(title);
        details.add(title);
        details.add(centered(firstLine));
        details.add(centered(secondLine));
        card.add(details, BorderLayout.CENTER);

        JButton button = new JButton(action);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> open.run());
        card.add(button, BorderLayout.SOUTH);
        return card;
    }

    private JLabel centered(String text) {
        return new JLabel(text, JLabel.CENTER);
    }
}
