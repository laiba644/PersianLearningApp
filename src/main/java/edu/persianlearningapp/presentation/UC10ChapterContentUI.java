package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import edu.persianlearningapp.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.DTO.UC10ChapterReadingDTO;

public class UC10ChapterContentUI extends JPanel {
    private static final long serialVersionUID = 1L;

    public UC10ChapterContentUI(UC10ChapterReadingDTO reading) {
        setLayout(new BorderLayout(8, 8));

        JLabel title = new JLabel(reading.getChapter().getTitle(), JLabel.RIGHT);
        AppStyle.heading(title);
        add(title, BorderLayout.NORTH);

        JTextArea contentArea = new JTextArea(buildChapterText(reading));
        contentArea.setEditable(false);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setFont(contentArea.getFont().deriveFont(18f));
        contentArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        contentArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(contentArea);
        scrollPane.setPreferredSize(new Dimension(520, 320));
        add(scrollPane, BorderLayout.CENTER);
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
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