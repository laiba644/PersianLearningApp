package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class LearningAreaNavigationUI extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String HOME = "home";
    private static final String ADMIN = "admin";
    private static final String LEARNER = "learner";
    private final CardLayout cards = new CardLayout();

    public LearningAreaNavigationUI(JComponent adminView, JComponent learnerView) {
        setLayout(cards);
        add(createHome(), HOME);
        add(withHomeButton(adminView), ADMIN);
        add(withHomeButton(learnerView), LEARNER);
        AppStyle.apply(this);
        cards.show(this, HOME);
    }

    private JPanel createHome() {
        JPanel home = new JPanel(new BorderLayout(10, 10));
        home.setBorder(BorderFactory.createEmptyBorder(25, 25, 25, 25));

        JLabel heading = new JLabel("فارسی سیکھنے کی ایپ", JLabel.CENTER);
        AppStyle.heading(heading);
        home.add(heading, BorderLayout.NORTH);

        JButton adminButton = new JButton("منتظم");
        adminButton.addActionListener(event -> cards.show(this, ADMIN));
        JButton learnerButton = new JButton("طالب علم");
        learnerButton.addActionListener(event -> cards.show(this, LEARNER));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        buttons.add(adminButton);
        buttons.add(learnerButton);
        home.add(buttons, BorderLayout.CENTER);
        return home;
    }

    private JPanel withHomeButton(JComponent view) {
        JButton homeButton = new JButton("مرکزی صفحہ");
        homeButton.addActionListener(event -> cards.show(this, HOME));
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEADING));
        header.add(homeButton);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(header, BorderLayout.NORTH);
        panel.add(view, BorderLayout.CENTER);
        return panel;
    }
}