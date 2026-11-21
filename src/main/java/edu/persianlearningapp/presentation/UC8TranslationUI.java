package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.util.Collections;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.*;
import java.util.regex.Pattern;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.business.IBusinessFacade;

public class UC8TranslationUI extends JPanel implements Observer {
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

    private final JTable table = new JTable(rows);
    private final JButton addButton = new JButton("نیا سوال");
    private final JButton editButton = new JButton("ترمیم کریں");
    private List<UC8TranslationQuestionDTO> questions = Collections.emptyList();

    public UC8TranslationUI(IBusinessFacade facade) {
        super(new BorderLayout(8, 8));
        this.facade = facade;
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JLabel label = new JLabel("باب منتخب کریں");
        label.setLabelFor(chapters);
        controls.add(label);
        controls.add(chapters);
        controls.add(addButton);
        controls.add(editButton);
        addButton.setEnabled(false);
        editButton.setEnabled(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(event ->
                editButton.setEnabled(addButton.isEnabled() && table.getSelectedRow() >= 0));
        addButton.addActionListener(event -> showEditor(null));
        editButton.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                showEditor(questions.get(table.convertRowIndexToModel(row)));
            }
        });
        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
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
            addButton.setEnabled(false);
            editButton.setEnabled(false);
            rows.setRowCount(0);
            status.setText("ابواب لوڈ نہیں ہو سکے۔");
        }
    }

    private void loadQuestions() {
        addButton.setEnabled(false);
        editButton.setEnabled(false);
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
            questions = facade.listTranslationQuestions(chapterId);
            for (UC8TranslationQuestionDTO question : questions) {
                rows.addRow(new Object[]{question.getDisplayOrder(), question.getSourceText(),
                        question.getModelTranslation()});
            }
            addButton.setEnabled(true);
            status.setText(rows.getRowCount() == 0 ? "اس باب میں ترجمے کا کوئی سوال موجود نہیں ہے۔" : "");
        } catch (RuntimeException ex) {
            rows.setRowCount(0);
            status.setText("ترجمے کے سوالات لوڈ نہیں ہو سکے۔");
        }
    }

    @Override
    public void update(Observable subject) {
        if (subject instanceof LearningEventSource) {
            String type = ((LearningEventSource) subject).getLatestEvent().getType();
            if ("CHAPTER_CREATED".equals(type) || "CHAPTER_UPDATED".equals(type)
                    || "CHAPTER_DELETED".equals(type)) {
                SwingUtilities.invokeLater(this::refreshChapters);
            }
        }
    }

    private void showEditor(UC8TranslationQuestionDTO original) {
        ChapterDTO chapter = chapterList.get(chapters.getSelectedIndex());
        JLabel message = new JLabel(" ");
        JTextArea source = textField(original == null ? "" : original.getSourceText(), message);
        JTextArea model = textField(original == null ? "" : original.getModelTranslation(), message);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(new JLabel("اصل عبارت"));
        form.add(new JScrollPane(source));
        form.add(new JLabel("نمونہ ترجمہ"));
        form.add(new JScrollPane(model));
        form.add(message);
        form.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        String title = "ترجمے کا سوال — " + chapter.getTitle();
        String[] options = {"محفوظ کریں", "منسوخ کریں"};
        while (JOptionPane.showOptionDialog(this, form, title, JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, options, options[0]) == 0) {
            try {
                UC8TranslationQuestionDTO draft = new UC8TranslationQuestionDTO(
                        original == null ? 0 : original.getQuestionId(), chapter.getId(),
                        source.getText(), model.getText(), original == null ? 0 : original.getDisplayOrder());
                if (original == null) {
                    facade.addTranslationQuestion(draft);
                } else {
                    draft.setAlternatives(original.getAlternatives());
                    facade.updateTranslationQuestion(draft);
                }
                loadQuestions();
                return;
            } catch (IllegalArgumentException | edu.persianlearningapp.business.BusinessException ex) {
                message.setText(ex.getMessage());
            } catch (RuntimeException ex) {
                message.setText("سوال محفوظ نہیں ہو سکا۔ دوبارہ کوشش کریں۔");
            }
        }
    }

    private static final Pattern INPUT = Pattern.compile(
            "(?:[\\p{IsArabic}&&\\p{L}]|[\\u064B-\\u065F\\u0670\\u200C\\u200D"
            + "0-9۰-۹٠-٩\\p{Zs}\\n\\r\\t.,!?؟،؛۔:;«»()'’“”\"/٪%-])*");

    private JTextArea textField(String value, JLabel message) {
        JTextArea field = new JTextArea(value, 3, 32);
        field.setLineWrap(true);
        field.setWrapStyleWord(true);
        field.setFont(table.getFont());
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
                    throws BadLocationException {
                replace(bypass, offset, 0, text, attributes);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int length, String text,
                    AttributeSet attributes) throws BadLocationException {
                if (text == null || INPUT.matcher(text).matches()) {
                    super.replace(bypass, offset, length, text, attributes);
                    message.setText(" ");
                } else {
                    message.setText("صرف فارسی یا اردو عبارت درج کریں۔");
                }
            }
        });
        return field;
    }
}
