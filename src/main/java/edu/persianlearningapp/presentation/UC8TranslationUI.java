package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.ComponentOrientation;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.*;
import java.util.regex.Pattern;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;

public class UC8TranslationUI extends JPanel implements Observer {
    private static final long serialVersionUID = 1L;
    private final IClientBusinessFacade facade;
    private final JComboBox<String> chapters = new JComboBox<>();
    private List<UC1ChapterDTO> chapterList = Collections.emptyList();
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

    public UC8TranslationUI(IClientBusinessFacade facade) {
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
        final int previousId = index < 0 ? -1 : chapterList.get(index).getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapters, addButton, editButton, deleteButton, upButton, downButton),
                () -> facade.listChapters(),
                loadedChapters -> {
                    chapterList = loadedChapters;
                    DefaultComboBoxModel<String> titles = new DefaultComboBoxModel<>();
                    int selected = 0;
                    for (UC1ChapterDTO chapter : chapterList) {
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
                },
                ex -> {
                    chapters.setModel(new DefaultComboBoxModel<String>());
                    addButton.setEnabled(false);
                    editButton.setEnabled(false);
                    rows.setRowCount(0);
                    status.setText("ابواب لوڈ نہیں ہو سکے۔");
                    RemoteFailurePresenter.handle(this, ex, facade, this::refreshChapters);
                });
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
        final int chapterId = chapterList.get(index).getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapters, addButton, editButton, deleteButton, upButton, downButton),
                () -> {
                    if (!facade.isTranslationEnabled(chapterId)) {
                        return null;
                    }
                    List<UC8TranslationQuestionDTO> loaded = facade.listTranslationQuestions(chapterId);
                    List<Integer> order = loaded.isEmpty()
                            ? Collections.emptyList()
                            : facade.getQuestionOrder(chapterId);
                    return new Object[] { loaded, order };
                },
                data -> {
                    if (data == null) {
                        status.setText("اس باب کے لیے ترجمے کی مشق فعال نہیں ہے۔");
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<UC8TranslationQuestionDTO> loaded = (List<UC8TranslationQuestionDTO>) data[0];
                    @SuppressWarnings("unchecked")
                    List<Integer> order = (List<Integer>) data[1];
                    questions = loaded;
                    chapterOrder = order;
                    for (UC8TranslationQuestionDTO question : questions) {
                        rows.addRow(new Object[]{question.getDisplayOrder(), question.getSourceText(),
                                question.getModelTranslation()});
                    }
                    addButton.setEnabled(true);
                    status.setText(rows.getRowCount() == 0 ? "اس باب میں ترجمے کا کوئی سوال موجود نہیں ہے۔" : "");
                },
                ex -> {
                    rows.setRowCount(0);
                    status.setText("ترجمے کے سوالات لوڈ نہیں ہو سکے۔");
                    RemoteFailurePresenter.handle(this, ex, facade, this::loadQuestions);
                });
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
        for (UC7UC8AcceptedAlternative answer : question.getAlternatives()) {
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
            RemoteTask.run(
                    this,
                    Arrays.asList(chapters, addButton, editButton, deleteButton, upButton, downButton),
                    () -> {
                        facade.deleteTranslationQuestion(question.getChapterId(), question.getQuestionId(), true);
                        return null;
                    },
                    ignored -> loadQuestions(),
                    ex -> {
                        status.setText("سوال حذف نہیں ہو سکا۔");
                        RemoteFailurePresenter.handle(this, ex, facade, this::loadQuestions);
                    });
        }
    }

    private void moveSelectedQuestion(int offset) {
        final UC8TranslationQuestionDTO question = selectedQuestion();
        if (question == null) {
            return;
        }
        RemoteTask.run(
                this,
                Arrays.asList(chapters, addButton, editButton, deleteButton, upButton, downButton),
                () -> {
                    List<Integer> order = new ArrayList<>(facade.getQuestionOrder(question.getChapterId()));
                    int from = order.indexOf(question.getQuestionId());
                    int to = from + offset;
                    if (from >= 0 && to >= 0 && to < order.size()) {
                        Collections.swap(order, from, to);
                        facade.saveQuestionOrder(question.getChapterId(), order);
                    }
                    return null;
                },
                ignored -> loadQuestions(),
                ex -> {
                    status.setText("سوال کی ترتیب محفوظ نہیں ہو سکی۔");
                    RemoteFailurePresenter.handle(this, ex, facade, this::loadQuestions);
                });
    }

    private void showEditor(UC8TranslationQuestionDTO original) {
        UC1ChapterDTO chapter = chapterList.get(chapters.getSelectedIndex());
        JLabel message = new JLabel(" ");
        JTextArea source = textField(original == null ? "" : original.getSourceText(), message);
        JTextArea model = textField(original == null ? "" : original.getModelTranslation(), message);
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(fieldHeading("اصل عبارت"));
        form.add(new JScrollPane(source));
        form.add(fieldHeading("نمونہ ترجمہ"));
        form.add(new JScrollPane(model));
        List<String> savedAnswers = new ArrayList<>();
        if (original != null) {
            for (UC7UC8AcceptedAlternative answer : original.getAlternatives()) {
                savedAnswers.add(answer.getAnswerText());
            }
        }
        String initialText = String.join("\n", savedAnswers);
        JTextArea alternatives = textField(initialText, message);
        form.add(fieldHeading("متبادل تراجم (اختیاری، ہر سطر پر ایک ترجمہ)"));
        form.add(new JScrollPane(alternatives));
        form.add(message);
        form.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        String title = "ترجمے کا سوال — " + chapter.getTitle();
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JButton save = new JButton("محفوظ کریں");
        JButton cancel = new JButton("منسوخ کریں");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.add(save);
        actions.add(cancel);
        actions.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));
        content.add(form, BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);
        content.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        save.addActionListener(event -> {
            try {
                UC8TranslationQuestionDTO draft = new UC8TranslationQuestionDTO(
                        original == null ? 0 : original.getQuestionId(), chapter.getId(),
                        source.getText(), model.getText(), original == null ? 0 : original.getDisplayOrder());
                String entered = alternatives.getText();
                List<String> answers = savedAnswers;
                if (!entered.equals(initialText)) {
                    answers = entered.isEmpty() ? Collections.emptyList()
                            : java.util.Arrays.asList(entered.split("\r?\n"));
                    if (answers.isEmpty() && !entered.isEmpty()) {
                        throw new IllegalArgumentException("متبادل ترجمہ درج کریں یا خانہ خالی چھوڑیں۔");
                    }
                    List<String> removed = new ArrayList<>(savedAnswers);
                    removed.removeAll(answers);
                    if (!removed.isEmpty() && !showEditorDialog(form,
                            removalPreview(removed), "پرانے متبادل ہٹانے کی تصدیق",
                            new String[]{"تصدیق کریں", "واپس جائیں"})) {
                        return;
                    }
                }
                for (String answer : answers) {
                    draft.addAlternative(new UC7UC8AcceptedAlternative(0, draft.getQuestionId(),
                            answer, draft.getAlternatives().size() + 1));
                }
                final UC8TranslationQuestionDTO finalDraft = draft;
                RemoteTask.run(
                        dialog,
                        Arrays.asList(save, cancel),
                        () -> {
                            if (original == null) {
                                facade.addTranslationQuestion(finalDraft);
                            } else {
                                facade.updateTranslationQuestion(finalDraft);
                            }
                            return null;
                        },
                        ignored -> {
                            dialog.dispose();
                            loadQuestions();
                        },
                        ex -> {
                            message.setText(ex.getMessage());
                            RemoteFailurePresenter.handle(dialog, ex, facade, this::loadQuestions);
                        });
            } catch (IllegalArgumentException ex) {
                message.setText(ex.getMessage());
            }
        });
        cancel.addActionListener(event -> dialog.dispose());

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(save);
        AppStyle.apply(content);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel fieldHeading(String title) {
        JPanel line = new JPanel(new BorderLayout());
        line.add(new JLabel(title, SwingConstants.RIGHT), BorderLayout.CENTER);
        return line;
    }

    private JPanel removalPreview(List<String> removed) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("یہ پرانے متبادل ہٹا دیے جائیں گے۔"), BorderLayout.NORTH);
        JTextArea preview = new JTextArea(String.join("\n", removed), 3, 32);
        preview.setEditable(false);
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        panel.add(new JScrollPane(preview), BorderLayout.CENTER);
        return panel;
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
