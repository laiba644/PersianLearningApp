package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

public class UC10ChapterContentUI extends JPanel {
    private static final long serialVersionUID = 1L;

    public UC10ChapterContentUI(UC10ChapterReadingDTO reading) {
        setLayout(new BorderLayout(8, 8));

        JLabel title = new JLabel(reading.getChapter().getTitle(), JLabel.RIGHT);
        AppStyle.heading(title);
        add(title, BorderLayout.NORTH);

        JScrollPane contentPane = createTextPane(buildChapterText(reading), 640, 360);
        add(contentPane, BorderLayout.CENTER);

        JButton glossaryButton = new JButton("لغت دیکھیں");
        AppStyle.styleDialogButton(glossaryButton);
        glossaryButton.addActionListener(event -> showGlossary(reading.getGlossaryEntries()));
        JPanel buttons = new JPanel();
        buttons.add(glossaryButton);
        add(buttons, BorderLayout.SOUTH);
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
    }

    private void showGlossary(List<UC4GlossaryEntryDTO> entries) {
        if (entries.isEmpty()) {
            JOptionPane.showMessageDialog(this, "اس باب کی لغت ابھی خالی ہے۔");
            return;
        }
        StringBuilder text = new StringBuilder();
        for (UC4GlossaryEntryDTO entry : entries) {
            text.append(entry.getPersianWord()).append(" — ")
                    .append(entry.getUrduMeaning()).append('\n');
        }
        JScrollPane glossaryPane = createTextPane(text.toString(), 600, 320);
        JOptionPane.showMessageDialog(this, glossaryPane, "باب کی لغت", JOptionPane.PLAIN_MESSAGE);
    }

    private JScrollPane createTextPane(String text, int width, int height) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        AppStyle.styleReadingText(area);
        area.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        area.setCaretPosition(0);

        JScrollPane pane = new JScrollPane(area);
        pane.setPreferredSize(new Dimension(width, height));
        pane.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return pane;
    }

    private String buildChapterText(UC10ChapterReadingDTO reading) {
        if (reading.getSections().isEmpty()) {
            return "اس باب میں ابھی کوئی حصہ شامل نہیں ہے۔";
        }
        StringBuilder text = new StringBuilder();
        for (UC10ChapterReadingDTO.Section section : reading.getSections()) {
            text.append("حصہ ").append(section.getComponent().getDisplayOrder()).append('\n');
            UC3ComponentContentDTO content = section.getContent();
            if (content == null) {
                text.append("اس حصے کا مواد ابھی شامل نہیں ہے۔\n\n");
                continue;
            }
            appendText(text, "فارسی متن", content.getPersianContent());
            appendText(text, "اردو وضاحت", content.getUrduContent());
            text.append('\n');
        }
        return text.toString();
    }

    private void appendText(StringBuilder text, String label, String value) {
        text.append(label).append(":\n");
        if (value == null || value.trim().isEmpty()) {
            text.append("ابھی شامل نہیں کیا گیا۔");
        } else {
            text.append(value);
        }
        text.append('\n');
    }
}