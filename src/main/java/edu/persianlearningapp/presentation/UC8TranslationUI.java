package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.util.Collections;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.business.IBusinessFacade;

public class UC8TranslationUI extends JPanel {
    private static final long serialVersionUID = 1L;
    private final IBusinessFacade facade;
    private final JComboBox<String> chapters = new JComboBox<>();
    private List<ChapterDTO> chapterList = Collections.emptyList();
    private final JLabel status = new JLabel();
    private final DefaultTableModel rows = new DefaultTableModel(
            new String[]{"ترتیب", "اصل عبارت", "نمونہ ترجمہ"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public UC8TranslationUI(IBusinessFacade facade) {
        super(new BorderLayout(8, 8));
        this.facade = facade;
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JLabel label = new JLabel("باب منتخب کریں");
        label.setLabelFor(chapters);
        controls.add(label);
        controls.add(chapters);
        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(rows)), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        chapters.addActionListener(event -> loadQuestions());
    }

    void refreshChapters() {
        int index = chapters.getSelectedIndex();
        int previousId = index < 0 ? -1 : chapterList.get(index).getId();
        try {
            chapterList = facade.listChapters();
            DefaultComboBoxModel<String> titles = new DefaultComboBoxModel<>();
            int selected = 0;
            for (ChapterDTO chapter : chapterList) {
                if (chapter.getId() == previousId) {
                    selected = titles.getSize();
                }
                titles.addElement(chapter.getTitle());
            }
            if (titles.getSize() > 0) {
                titles.setSelectedItem(titles.getElementAt(selected));
            }
            chapters.setModel(titles);
            loadQuestions();
        } catch (RuntimeException ex) {
            chapters.setModel(new DefaultComboBoxModel<String>());
            rows.setRowCount(0);
            status.setText("ابواب لوڈ نہیں ہو سکے۔");
        }
    }

    private void loadQuestions() {
        rows.setRowCount(0);
        int index = chapters.getSelectedIndex();
        if (index < 0) {
            status.setText("کوئی باب موجود نہیں ہے۔");
            return;
        }
        int chapterId = chapterList.get(index).getId();
        try {
            if (!facade.isTranslationEnabled(chapterId)) {
                status.setText("اس باب کے لیے ترجمے کی مشق فعال نہیں ہے۔");
                return;
            }
            for (UC8TranslationQuestionDTO question : facade.listTranslationQuestions(chapterId)) {
                rows.addRow(new Object[]{question.getDisplayOrder(), question.getSourceText(),
                        question.getModelTranslation()});
            }
            status.setText(rows.getRowCount() == 0 ? "اس باب میں ترجمے کا کوئی سوال موجود نہیں ہے۔" : "");
        } catch (RuntimeException ex) {
            rows.setRowCount(0);
            status.setText("ترجمے کے سوالات لوڈ نہیں ہو سکے۔");
        }
    }
}
