package edu.persianlearningapp.presentation;
import java.awt.BorderLayout;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import edu.persianlearningapp.DTO.ChapterDTO;
public class UC5MultipleChoiceUI extends JPanel {
private static final long serialVersionUID = 1L;
private final JComboBox<ChapterDTO> chapterBox = new JComboBox<ChapterDTO>();
public UC5MultipleChoiceUI() {
setLayout(new BorderLayout(10, 10));
setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
JPanel topPanel = new JPanel(new BorderLayout(10, 15));
JLabel heading = new JLabel("کثیر الانتخابی سوالات", JLabel.CENTER);
AppStyle.heading(heading);
topPanel.add(heading, BorderLayout.NORTH);
JPanel chapterPanel = new JPanel(new BorderLayout(10, 0));
chapterPanel.add(new JLabel("باب منتخب کریں:"), BorderLayout.EAST);
chapterPanel.add(chapterBox, BorderLayout.CENTER);
topPanel.add(chapterPanel, BorderLayout.CENTER);
add(topPanel, BorderLayout.NORTH);
}
}