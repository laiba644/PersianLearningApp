package edu.persianlearningapp.presentation;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
public class UC5MultipleChoiceUI extends JPanel {
    private static final long serialVersionUID = 1L;
    public UC5MultipleChoiceUI() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JLabel heading = new JLabel("کثیر الانتخابی سوالات", JLabel.CENTER);
        AppStyle.heading(heading);
        add(heading, BorderLayout.NORTH);
    }
}