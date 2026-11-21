package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.*;
import java.util.regex.Pattern;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.AcceptedAlternative;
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
    private List<Integer> chapterOrder = Collections.emptyList();
    private final JButton deleteButton = new JButton("سوال حذف کریں");
    private final JButton upButton = new JButton("اوپر");
    private final JButton downButton = new JButton("نیچے");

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
        controls.add(deleteButton);
        controls.add(upButton);
        controls.add(downButton);
        addButton.setEnabled(false);
        editButton.setEnabled(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(event -> updateSelectionButtons());
        updateSelectionButtons();
        deleteButton.addActionListener(event -> deleteSelectedQuestion());
        upButton.addActionListener(event -> moveSelectedQuestion(-1));
        downButton.addActionListener(event -> moveSelectedQuestion(1));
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
            chapterOrder = questions.isEmpty() ? Collections.emptyList() : facade.getQuestionOrder(chapterId);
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

    private UC8TranslationQuestionDTO selectedQuestion() {
        int row = table.getSelectedRow();
        return row < 0 ? null : questions.get(table.convertRowIndexToModel(row));
    }

    private void updateSelectionButtons() {
        UC8TranslationQuestionDTO question = selectedQuestion();
        boolean selected = addButton.isEnabled() && question != null;
        editButton.setEnabled(selected);
        deleteButton.setEnabled(selected);
        int position = selected ? chapterOrder.indexOf(question.getQuestionId()) : -1;
        upButton.setEnabled(position > 0);
        downButton.setEnabled(position >= 0 && position + 1 < chapterOrder.size());
    }

    private void deleteSelectedQuestion() {
        UC8TranslationQuestionDTO question = selectedQuestion();
        if (question == null) {
            return;
        }
        StringBuilder details = new StringBuilder("اصل عبارت\n").append(question.getSourceText());
        details.append("\n\nنمونہ ترجمہ\n").append(question.getModelTranslation());
        details.append("\n\nساتھ حذف ہونے والے متبادل تراجم");
        if (question.getAlternatives().isEmpty()) {
            details.append("\nکوئی نہیں");
        }
        for (AcceptedAlternative answer : question.getAlternatives()) {
            details.append("\n• ").append(answer.getAnswerText());
        }
        JTextArea preview = new JTextArea(details.toString(), 8, 32);
        preview.setEditable(false);
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        preview.setFont(table.getFont());
        preview.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        preview.setCaretPosition(0);
        String[] options = {"حذف کریں", "منسوخ کریں"};
        int choice = JOptionPane.showOptionDialog(this, new JScrollPane(preview), "یہ سوال حذف کریں؟",
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        if (choice == 0) {
            try {
                facade.deleteTranslationQuestion(question.getChapterId(), question.getQuestionId(), true);
                loadQuestions();
            } catch (RuntimeException ex) {
                status.setText("سوال حذف نہیں ہو سکا۔");
            }
        }
    }

    private void moveSelectedQuestion(int offset) {
        UC8TranslationQuestionDTO question = selectedQuestion();
        if (question == null) {
            return;
        }
        try {
            List<Integer> order = new ArrayList<>(facade.getQuestionOrder(question.getChapterId()));
            int from = order.indexOf(question.getQuestionId());
            int to = from + offset;
            if (from >= 0 && to >= 0 && to < order.size()) {
                Collections.swap(order, from, to);
                facade.saveQuestionOrder(question.getChapterId(), order);
            }
            loadQuestions();
            for (int i = 0; i < rows.getRowCount(); i++) {
                if (questions.get(i).getQuestionId() == question.getQuestionId()) {
                    int row = table.convertRowIndexToView(i);
                    table.setRowSelectionInterval(row, row);
                    break;
                }
            }
        } catch (RuntimeException ex) {
            status.setText("سوال کی ترتیب محفوظ نہیں ہو سکی۔");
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
        DefaultListModel<String> alternatives = new DefaultListModel<>();
        if (original != null) {
            for (AcceptedAlternative answer : original.getAlternatives()) {
                alternatives.addElement(answer.getAnswerText());
            }
        }
        form.add(new JLabel("متبادل تراجم (اختیاری)"));
        form.add(alternativesPanel(alternatives));
        form.add(message);
        form.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        String title = "ترجمے کا سوال — " + chapter.getTitle();
        String[] options = {"محفوظ کریں", "منسوخ کریں"};
        while (showEditorDialog(this, form, title, options)) {
            try {
                UC8TranslationQuestionDTO draft = new UC8TranslationQuestionDTO(
                        original == null ? 0 : original.getQuestionId(), chapter.getId(),
                        source.getText(), model.getText(), original == null ? 0 : original.getDisplayOrder());
                for (int i = 0; i < alternatives.size(); i++) {
                    draft.addAlternative(new AcceptedAlternative(0, draft.getQuestionId(),
                            alternatives.get(i), i + 1));
                }
                if (original == null) {
                    facade.addTranslationQuestion(draft);
                } else {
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

    private JPanel alternativesPanel(DefaultListModel<String> answers) {
        JPanel panel = new JPanel(new BorderLayout());
        JList<String> list = new JList<>(answers);
        list.setVisibleRowCount(3);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(list), BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JButton add = new JButton("شامل کریں");
        JButton edit = new JButton("ترمیم");
        JButton remove = new JButton("حذف");
        JButton up = new JButton("اوپر");
        JButton down = new JButton("نیچے");
        controls.add(add);
        controls.add(edit);
        controls.add(remove);
        controls.add(up);
        controls.add(down);
        panel.add(controls, BorderLayout.SOUTH);
        Runnable updateButtons = () -> {
            int index = list.getSelectedIndex();
            edit.setEnabled(index >= 0);
            remove.setEnabled(index >= 0);
            up.setEnabled(index > 0);
            down.setEnabled(index >= 0 && index + 1 < answers.size());
        };
        list.addListSelectionListener(event -> updateButtons.run());
        add.addActionListener(event -> editAlternative(list, answers, -1));
        edit.addActionListener(event -> editAlternative(list, answers, list.getSelectedIndex()));
        up.addActionListener(event -> moveAlternative(list, answers, -1));
        down.addActionListener(event -> moveAlternative(list, answers, 1));
        remove.addActionListener(event -> {
            int index = list.getSelectedIndex();
            String[] choices = {"حذف کریں", "منسوخ کریں"};
            if (JOptionPane.showOptionDialog(panel, list.getSelectedValue(), "یہ متبادل ترجمہ حذف کریں؟",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, choices, choices[1]) == 0) {
                answers.remove(index);
                list.setSelectedIndex(Math.min(index, answers.size() - 1));
                updateButtons.run();
            }
        });
        updateButtons.run();
        return panel;
    }

    private void moveAlternative(JList<String> list, DefaultListModel<String> answers, int offset) {
        int from = list.getSelectedIndex();
        int to = from + offset;
        String answer = answers.remove(from);
        answers.add(to, answer);
        list.setSelectedIndex(to);
        list.ensureIndexIsVisible(to);
    }

    private void editAlternative(JList<String> list, DefaultListModel<String> answers, int index) {
        JLabel feedback = new JLabel(" ");
        JTextArea field = textField(index < 0 ? "" : answers.get(index), feedback);
        JPanel editor = new JPanel(new BorderLayout());
        editor.add(new JScrollPane(field), BorderLayout.CENTER);
        editor.add(feedback, BorderLayout.SOUTH);
        editor.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        String[] choices = {"قبول کریں", "منسوخ کریں"};
        if (showEditorDialog(list, editor, "متبادل ترجمہ", choices)) {
            if (index < 0) {
                index = answers.size();
                answers.addElement(field.getText());
            } else {
                answers.set(index, field.getText());
            }
            list.setSelectedIndex(index);
            list.ensureIndexIsVisible(index);
        }
    }

    private boolean showEditorDialog(JComponent parent, JPanel form, String title, String[] choices) {
        JOptionPane pane = new JOptionPane(form, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, choices, choices[0]);
        JDialog dialog = pane.createDialog(parent, title);
        AppStyle.apply(pane);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        dialog.dispose();
        return choices[0].equals(pane.getValue());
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
