package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import edu.persianlearningapp.DTO.LearningEventDTO;
import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public final class UC9PersianTypingUI extends JPanel implements Observer {
    private static final long serialVersionUID = 1L;

    private final IClientBusinessFacade businessFacade;
    private final LearningEventSource events;
    private final Confirmation confirmation;
    private final JComboBox<UC1ChapterDTO> chapters = new JComboBox<>();
    private final JLabel status = new JLabel(" ", SwingConstants.RIGHT);
    private final DefaultTableModel rows = new DefaultTableModel(
            new String[] {"ترتیب", "سوال کا متن", "نمونہ جواب"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(rows);
    private final JButton add = new JButton("نیا سوال");
    private final JButton view = new JButton("سوال دیکھیں");
    private final JButton edit = new JButton("ترمیم کریں");
    private final JButton delete = new JButton("سوال حذف کریں");
    private final JButton up = new JButton("اوپر");
    private final JButton down = new JButton("نیچے");

    private List<UC9PersianTypingQuestionDTO> questions = Collections.emptyList();
    private List<Integer> chapterOrder = Collections.emptyList();
    private boolean enabled;
    private boolean loadingChapters;
    private boolean observing;

    public UC9PersianTypingUI(IClientBusinessFacade businessFacade, LearningEventSource events) {
        this(businessFacade, events, UC9PersianTypingUI::confirmRemoval);
    }

    UC9PersianTypingUI(IClientBusinessFacade businessFacade, LearningEventSource events, Confirmation confirmation) {
        super(new BorderLayout(8, 8));
        this.businessFacade = businessFacade;
        this.events = events;
        this.confirmation = confirmation;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel chapterLabel = new JLabel("باب منتخب کریں");
        chapterLabel.setLabelFor(chapters);
        chapters.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                String title = value instanceof UC1ChapterDTO ? ((UC1ChapterDTO) value).getTitle() : "";
                return super.getListCellRendererComponent(list, title,
                        index, selected, focused);
            }
        });
        JPanel chapterRow = new JPanel(new BorderLayout(8, 0));
        chapterRow.add(chapterLabel, BorderLayout.LINE_START);
        chapterRow.add(chapters, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        actions.add(add);
        actions.add(view);
        actions.add(edit);
        actions.add(delete);
        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 8));
        controls.add(chapterRow);
        controls.add(actions);
        add(controls, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.getAccessibleContext().setAccessibleName("فارسی ٹائپنگ کے سوالات");
        DefaultTableCellRenderer orderColumn = new DefaultTableCellRenderer();
        orderColumn.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(orderColumn);
        table.getColumnModel().getColumn(0).setPreferredWidth(85);
        table.getColumnModel().getColumn(0).setMaxWidth(105);
        DefaultTableCellRenderer answerColumn = new DefaultTableCellRenderer();
        answerColumn.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(1).setCellRenderer(answerColumn);
        table.getColumnModel().getColumn(2).setCellRenderer(answerColumn);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel ordering = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        ordering.add(up);
        ordering.add(down);
        up.getAccessibleContext().setAccessibleName("منتخب سوال اوپر کریں");
        down.getAccessibleContext().setAccessibleName("منتخب سوال نیچے کریں");
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.add(ordering, BorderLayout.LINE_START);
        footer.add(status, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        chapters.addActionListener(event -> {
            if (!loadingChapters) {
                loadQuestions(-1);
            }
        });
        table.getSelectionModel().addListSelectionListener(event -> updateButtons());
        add.addActionListener(event -> {
            UC1ChapterDTO chapter = selectedChapter();
            if (chapter != null) {
                openEditor(chapter.getId(), null);
            }
        });
        view.addActionListener(event -> withSelectedQuestion(this::viewQuestion));
        edit.addActionListener(event -> withSelectedQuestion(question -> openEditor(question.getChapterId(), question)));
        delete.addActionListener(event -> withSelectedQuestion(this::deleteQuestion));
        up.addActionListener(event -> moveQuestion(-1));
        down.addActionListener(event -> moveQuestion(1));
        updateButtons();
        AppStyle.apply(this);
    }

    void refreshChapters() {
        final UC1ChapterDTO previousChapter = selectedChapter();
        final UC9PersianTypingQuestionDTO previousQuestion = selectedQuestion();
        RemoteTask.run(
                this,
                Arrays.asList(chapters, add, view, edit, delete, up, down),
                () -> businessFacade.listChapters(),
                loadedChapters -> {
                    DefaultComboBoxModel<UC1ChapterDTO> model = new DefaultComboBoxModel<>();
                    for (UC1ChapterDTO chapter : loadedChapters) {
                        model.addElement(chapter);
                        if (previousChapter != null && chapter.getId() == previousChapter.getId()) {
                            model.setSelectedItem(chapter);
                        }
                    }
                    setChapterModel(model);
                    loadQuestions(previousQuestion == null ? -1 : previousQuestion.getQuestionId());
                },
                ex -> {
                    setChapterModel(new DefaultComboBoxModel<>());
                    clearQuestions();
                    status.setText("ابواب لوڈ نہیں ہو سکے۔");
                    RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshChapters);
                });
    }

    private void setChapterModel(DefaultComboBoxModel<UC1ChapterDTO> model) {
        loadingChapters = true;
        try {
            chapters.setModel(model);
        } finally {
            loadingChapters = false;
        }
    }

    private void loadQuestions(int selectedQuestionId) {
        loadQuestions(selectedQuestionId, null);
    }

    private void loadQuestions(int selectedQuestionId, String statusAfterLoad) {
        clearQuestions();
        UC1ChapterDTO chapter = selectedChapter();
        if (chapter == null) {
            status.setText("کوئی باب موجود نہیں ہے۔");
            return;
        }

        final int chapterId = chapter.getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapters, add, view, edit, delete, up, down),
                () -> {
                    if (!businessFacade.isPersianTypingEnabled(chapterId)) {
                        return null;
                    }
                    List<UC9PersianTypingQuestionDTO> loaded =
                            new ArrayList<>(businessFacade.listPersianTypingQuestions(chapterId));
                    List<Integer> order = loaded.size() > 1
                            ? new ArrayList<>(businessFacade.getQuestionOrder(chapterId))
                            : Collections.emptyList();
                    return new Object[] { loaded, order };
                },
                data -> {
                    if (data == null) {
                        status.setText("مشقوں کے انتخاب میں اس باب کے لیے فارسی ٹائپنگ فعال کریں۔");
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    List<UC9PersianTypingQuestionDTO> loaded = (List<UC9PersianTypingQuestionDTO>) data[0];
                    @SuppressWarnings("unchecked")
                    List<Integer> order = (List<Integer>) data[1];
                    questions = loaded;
                    chapterOrder = order;
                    enabled = true;
                    int rowNumber = 1;
                    for (UC9PersianTypingQuestionDTO question : questions) {
                        rows.addRow(new Object[] {rowNumber++, oneLine(question.getPrompt()),
                                oneLine(question.getModelAnswer())});
                    }
                    selectQuestion(selectedQuestionId);
                    status.setText(statusAfterLoad != null
                            ? statusAfterLoad
                            : (questions.isEmpty() ? "اس باب میں فارسی ٹائپنگ کا کوئی سوال موجود نہیں ہے۔" : " "));
                    updateButtons();
                },
                ex -> {
                    clearQuestions();
                    status.setText("فارسی ٹائپنگ کے سوالات لوڈ نہیں ہو سکے۔");
                    RemoteFailurePresenter.handle(this, ex, businessFacade, () -> loadQuestions(selectedQuestionId));
                });
    }

    private void clearQuestions() {
        enabled = false;
        questions = Collections.emptyList();
        chapterOrder = Collections.emptyList();
        rows.setRowCount(0);
        updateButtons();
    }

    private UC1ChapterDTO selectedChapter() {
        return (UC1ChapterDTO) chapters.getSelectedItem();
    }

    private UC9PersianTypingQuestionDTO selectedQuestion() {
        int row = table.getSelectedRow();
        return row >= 0 && row < questions.size() ? questions.get(row) : null;
    }

    private void selectQuestion(int questionId) {
        for (int row = 0; row < questions.size(); row++) {
            if (questions.get(row).getQuestionId() == questionId) {
                table.setRowSelectionInterval(row, row);
                table.scrollRectToVisible(table.getCellRect(row, 0, true));
                return;
            }
        }
    }

    private void updateButtons() {
        int row = table.getSelectedRow();
        boolean selected = enabled && selectedQuestion() != null;
        add.setEnabled(enabled);
        view.setEnabled(selected);
        edit.setEnabled(selected);
        delete.setEnabled(selected);
        up.setEnabled(selected && row > 0);
        down.setEnabled(selected && row + 1 < questions.size());
    }

    private void withSelectedQuestion(Consumer<UC9PersianTypingQuestionDTO> action) {
        final UC9PersianTypingQuestionDTO selected = selectedQuestion();
        if (selected == null) {
            return;
        }
        RemoteTask.run(
                this,
                Arrays.asList(chapters, add, view, edit, delete, up, down),
                () -> businessFacade.getPersianTypingQuestion(selected.getChapterId(), selected.getQuestionId()),
                action,
                ex -> {
                    status.setText(ex.getMessage());
                    RemoteFailurePresenter.handle(this, ex, businessFacade,
                            () -> loadQuestions(selected.getQuestionId()));
                });
    }

    private void openEditor(int chapterId, UC9PersianTypingQuestionDTO original) {
        UC9PersianTypingEditor editor = new UC9PersianTypingEditor(chapterId, original, confirmation);
        String title = original == null ? "نیا فارسی ٹائپنگ سوال" : "فارسی ٹائپنگ سوال کی ترمیم";
        editor.openAsync(this, title, (draft, onSuccess, onFailure) -> RemoteTask.run(
                editor,
                null,
                () -> {
                    if (original == null) {
                        return businessFacade.addPersianTypingQuestion(draft);
                    }
                    businessFacade.updatePersianTypingQuestion(draft);
                    return draft.getQuestionId();
                },
                questionId -> {
                    onSuccess.run();
                    loadQuestions(questionId);
                },
                onFailure));
    }

    private void viewQuestion(UC9PersianTypingQuestionDTO question) {
        String close = "بند کریں";
        JOptionPane pane = new JOptionPane(preview(details(question), 8), JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new String[] {close}, close);
        UC9PersianTypingEditor.showOptionPane(this, pane, "فارسی ٹائپنگ کا سوال");
    }

    private void deleteQuestion(UC9PersianTypingQuestionDTO question) {
        final boolean confirmed = confirmation.confirm(this, "یہ سوال اور اس کے جوابات حذف کریں؟",
                details(question), 8);
        RemoteTask.run(
                this,
                Arrays.asList(chapters, add, view, edit, delete, up, down),
                () -> {
                    businessFacade.deletePersianTypingQuestion(question.getChapterId(), question.getQuestionId(), confirmed);
                    return null;
                },
                ignored -> {
                    if (confirmed) {
                        loadQuestions(-1);
                    }
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade,
                        () -> loadQuestions(question.getQuestionId())));
    }

    private void moveQuestion(int offset) {
        UC9PersianTypingQuestionDTO selected = selectedQuestion();
        int targetRow = table.getSelectedRow() + offset;
        if (selected == null || targetRow < 0 || targetRow >= questions.size()) {
            return;
        }
        final int chapterId = selected.getChapterId();
        final int selectedId = selected.getQuestionId();
        final int targetId = questions.get(targetRow).getQuestionId();
        RemoteTask.run(
                this,
                Arrays.asList(chapters, add, view, edit, delete, up, down),
                () -> {
                    List<Integer> order = new ArrayList<>(businessFacade.getQuestionOrder(chapterId));
                    int from = order.indexOf(selectedId);
                    int to = order.indexOf(targetId);
                    if (!chapterOrder.equals(order) || from < 0 || to < 0 || Integer.signum(to - from) != offset) {
                        return Boolean.FALSE;
                    }
                    // Swap the two Persian questions in the full chapter order, keeping the other slots intact.
                    Collections.swap(order, from, to);
                    businessFacade.saveQuestionOrder(chapterId, order);
                    return Boolean.TRUE;
                },
                moved -> loadQuestions(selectedId, moved ? null : "ترتیب بدل گئی ہے۔ فہرست سے دوبارہ ترتیب دیں۔"),
                ex -> {
                    loadQuestions(selectedId);
                    status.setText("سوال کی ترتیب محفوظ نہیں ہو سکی۔");
                    RemoteFailurePresenter.handle(this, ex, businessFacade, () -> loadQuestions(selectedId));
                });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!observing) {
            events.addObserver(this);
            observing = true;
        }
    }

    @Override
    public void removeNotify() {
        if (observing) {
            events.removeObserver(this);
            observing = false;
        }
        super.removeNotify();
    }

    @Override
    public void update(Observable subject) {
        if (subject != events) {
            return;
        }
        LearningEventDTO event = events.getLatestEvent();
        if (event != null && event.getType().startsWith("CHAPTER_")) {
            SwingUtilities.invokeLater(() -> {
                if (observing) {
                    refreshChapters();
                }
            });
        }
    }

    private static String details(UC9PersianTypingQuestionDTO question) {
        StringBuilder result = new StringBuilder("سوال کا متن\n").append(question.getPrompt())
                .append("\n\nنمونہ جواب\n").append(question.getModelAnswer())
                .append("\n\nمتبادل جوابات");
        if (question.getAlternatives().isEmpty()) {
            result.append("\nکوئی نہیں");
        }
        for (UC9AcceptedAlternativeDTO alternative : question.getAlternatives()) {
            result.append("\n• ").append(alternative.getAnswerText());
        }
        return result.toString();
    }

    static String oneLine(String text) {
        return text.replace('\n', ' ').replace('\r', ' ');
    }

    private static JScrollPane preview(String text, int rows) {
        JTextArea area = UC9PersianTypingEditor.answerArea(text, rows);
        area.setEditable(false);
        return new JScrollPane(area);
    }

    private static boolean confirmRemoval(Component parent, String title, String text, int rows) {
        String confirm = "حذف کریں";
        String cancel = "منسوخ کریں";
        JOptionPane pane = new JOptionPane(preview(text, rows), JOptionPane.WARNING_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new String[] {confirm, cancel}, cancel);
        return confirm.equals(UC9PersianTypingEditor.showOptionPane(parent, pane, title));
    }

    @FunctionalInterface
    interface Confirmation {
        boolean confirm(Component parent, String title, String text, int rows);
    }
}
