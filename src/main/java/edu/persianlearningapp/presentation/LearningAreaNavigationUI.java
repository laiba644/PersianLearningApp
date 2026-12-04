package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

public class LearningAreaNavigationUI extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final String HOME = "home";
    private static final String ADMIN = "admin";
    private static final String LEARNER = "learner";
    private final CardLayout cards = new CardLayout();

    public LearningAreaNavigationUI(JComponent adminView, JComponent learnerView) {
        setLayout(cards);
        add(withHomeButton(adminView), ADMIN);
        add(withHomeButton(learnerView), LEARNER);
        AppStyle.apply(this);
        add(new WelcomeRolePanel(
                () -> cards.show(this, LEARNER),
                () -> cards.show(this, ADMIN)), HOME);
        cards.show(this, HOME);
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
