package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;

import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;

public class UC7SentenceCompletionUI extends JPanel implements Observer{

    private static final int COL_ID = 0;
    private static final int COL_SENTENCE = 1;
    private static final int COL_MODEL = 2;
    private static final int COL_ALTERNATIVES = 3;
    
    private final IClientBusinessFacade businessFacade;
    private UC1ChapterDTO lastSelectedChapter;
    private final JComboBox<UC1ChapterDTO> chapterBox;

    private final DefaultTableModel tableModel;
    private final JTable questionTable;

    private final JTextField sentenceField;
    private final JTextField modelAnswerField;
    private final JTextArea alternativesArea;

    private final JButton addButton;
    private final JButton editButton;
    private final JButton deleteButton;
    private final JButton clearButton;
    
    private final JButton moveUpButton;
    private final JButton moveDownButton;
    private final JButton saveOrderButton;
    private final Font rtlFont;
    
    private final LearningEventSource eventSource;

    private boolean loadingChapters = false;
    private boolean orderChanged = false;
    private boolean sentenceCompletionEnabled = false;

    public UC7SentenceCompletionUI(
            IClientBusinessFacade businessFacade,
            LearningEventSource eventSource) {

        this.businessFacade = businessFacade;
        this.eventSource = eventSource;
        this.rtlFont = new Font("Arial", Font.PLAIN, 18);

        tableModel = new DefaultTableModel(
                new Object[]{
                        "نمبر",
                        "نامکمل جملہ",
                        "درست جواب",
                        "متبادل جوابات"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
            
        };
        

        questionTable = buildTable();

        sentenceField = new JTextField(25);
        modelAnswerField = new JTextField(25);
        alternativesArea = new JTextArea(4, 25);

        configureTextComponents();

        chapterBox = new JComboBox<UC1ChapterDTO>();

        addButton = new JButton("اضافہ کریں");
        editButton = new JButton("ترمیم کریں");
        deleteButton = new JButton("حذف کریں");
        clearButton = new JButton("صاف کریں");
        moveUpButton = new JButton("اوپر");
        moveDownButton = new JButton("نیچے");
        saveOrderButton = new JButton("ترتیب محفوظ کریں");
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildNorthPanel(), BorderLayout.NORTH);
        add(new JScrollPane(questionTable), BorderLayout.CENTER);
        add(buildSouthPanel(), BorderLayout.SOUTH);
        
        configureActions();
        eventSource.addObserver(this);

        
        loadChapters();
        updateButtons();
    }

    private JPanel buildNorthPanel() {

        JPanel north = new JPanel(new BorderLayout(5, 5));

        JLabel title = new JLabel(
                "جملہ مکمل کرنے کی مشق",
                SwingConstants.CENTER
        );

        title.setFont(rtlFont);

        JPanel controls = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        JLabel chapterLabel = new JLabel("باب منتخب کریں:");

        JButton refreshButton = new JButton("تازہ کریں");

        controls.add(chapterLabel);
        controls.add(chapterBox);
        controls.add(refreshButton);
        controls.add(moveUpButton);
        controls.add(moveDownButton);
        controls.add(saveOrderButton);

        refreshButton.addActionListener(e -> {

            if (!resolvePendingOrder()) {
                return;
            }

            loadChapters();
        });

        chapterBox.addActionListener(e -> {

            if (loadingChapters) {
                return;
            }

            UC1ChapterDTO selectedChapter = getSelectedChapter();

            if (selectedChapter == null) {
                return;
            }

            if (orderChanged) {

                Object[] options = {
                        "Save",
                        "Discard",
                        "Cancel"
                };

                int choice = JOptionPane.showOptionDialog(
                        this,
                        "Previous chapter ki ordering save nahi hui.\n"
                                + "Aap kya karna chahte hain?",
                        "Unsaved Ordering",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.WARNING_MESSAGE,
                        null,
                        options,
                        options[0]
                );

                // Save previous chapter's ordering.
                if (choice == 0) {

                    if (!handleSaveOrder(lastSelectedChapter, false)) {

                        restorePreviousChapter();
                        return;
                    }

                } else if (choice == 1) {

                    // Discard previous chapter's local ordering.
                    orderChanged = false;

                } else {

                    // Cancel chapter switching.
                    restorePreviousChapter();
                    return;
                }
            }

            lastSelectedChapter = selectedChapter;

            refreshTable();
            clearFields();
        });

        north.add(title, BorderLayout.NORTH);
        north.add(controls, BorderLayout.SOUTH);

        return north;
    }
    
    private void restorePreviousChapter() {

        loadingChapters = true;

        try {
            chapterBox.setSelectedItem(lastSelectedChapter);
        } finally {
            loadingChapters = false;
        }

        updateButtons();
    }

    private JTable buildTable() {

        JTable table = new JTable(tableModel);

        table.setFont(rtlFont);
        table.setRowHeight(35);
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        table.getTableHeader().setFont(rtlFont);

        table.getColumnModel()
                .getColumn(COL_ID)
                .setMinWidth(0);

        table.getColumnModel()
                .getColumn(COL_ID)
                .setMaxWidth(0);

        table.getColumnModel()
                .getColumn(COL_ID)
                .setWidth(0);

        table.getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {
                prefillFieldsFromSelection();
                updateButtons();
            }
        });

        return table;
    }

    private JPanel buildSouthPanel() {

        JPanel south = new JPanel(new GridBagLayout());

        south.setBorder(
                BorderFactory.createTitledBorder("سوال کی معلومات")
        );

        GridBagConstraints c = new GridBagConstraints();

        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 0;

        south.add(new JLabel("نامکمل جملہ:"), c);

        c.gridx = 1;
        c.weightx = 1;

        south.add(sentenceField, c);

        c.gridx = 0;
        c.gridy = 1;
        c.weightx = 0;

        south.add(new JLabel("درست جواب:"), c);

        c.gridx = 1;
        c.weightx = 1;

        south.add(modelAnswerField, c);

        c.gridx = 0;
        c.gridy = 2;
        c.weightx = 0;
        c.anchor = GridBagConstraints.NORTH;

        south.add(new JLabel("متبادل جوابات:"), c);

        c.gridx = 1;
        c.weightx = 1;

        south.add(
                new JScrollPane(alternativesArea),
                c
        );

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        buttons.add(addButton);
        buttons.add(editButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        c.weightx = 1;

        south.add(buttons, c);

        return south;
    }

    private void configureTextComponents() {

        sentenceField.setFont(rtlFont);
        modelAnswerField.setFont(rtlFont);
        alternativesArea.setFont(rtlFont);

        sentenceField.setComponentOrientation(
                java.awt.ComponentOrientation.RIGHT_TO_LEFT
        );

        modelAnswerField.setComponentOrientation(
                java.awt.ComponentOrientation.RIGHT_TO_LEFT
        );

        alternativesArea.setComponentOrientation(
                java.awt.ComponentOrientation.RIGHT_TO_LEFT
        );

        alternativesArea.setLineWrap(true);
        alternativesArea.setWrapStyleWord(true);
    }
    
    private void moveSelectedQuestion(int direction) {

        int selectedRow = questionTable.getSelectedRow();
        
        if (selectedRow < 0) {
            return;
        }

        int targetRow = selectedRow + direction;

        if (targetRow < 0 || targetRow >= tableModel.getRowCount()) {
            return;
        }

        orderChanged = true;

        // Temporarily store the selected row's data.
        Object[] selectedData = new Object[tableModel.getColumnCount()];

        for (int column = 0; column < tableModel.getColumnCount(); column++) {
            selectedData[column] = tableModel.getValueAt(selectedRow, column);
        }

        // Get the target row's data.
        Object[] targetData = new Object[tableModel.getColumnCount()];

        for (int column = 0; column < tableModel.getColumnCount(); column++) {
            targetData[column] = tableModel.getValueAt(targetRow, column);
        }

        // Swap both rows.
        for (int column = 0; column < tableModel.getColumnCount(); column++) {
            tableModel.setValueAt(targetData[column], selectedRow, column);
            tableModel.setValueAt(selectedData[column], targetRow, column);
        }

        questionTable.setRowSelectionInterval(targetRow, targetRow);

        updateButtons();
    }
    

    private boolean handleSaveOrder(
            UC1ChapterDTO chapter,
            boolean refreshAfterSave) {

        if (chapter == null) {
            return false;
        }

        final int chapterId = chapter.getId();
        final List<Integer> uc7Order = new ArrayList<Integer>();
        for (int row = 0; row < tableModel.getRowCount(); row++) {
            int questionId = Integer.parseInt(tableModel.getValueAt(row, COL_ID).toString());
            uc7Order.add(questionId);
        }

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addButton, editButton, deleteButton, moveUpButton, moveDownButton, saveOrderButton),
                () -> {
                    List<Integer> completeOrder = new ArrayList<Integer>(businessFacade.getQuestionOrder(chapterId));
                    int foundCount = 0;
                    for (Integer id : completeOrder) {
                        if (uc7Order.contains(id)) {
                            foundCount++;
                        }
                    }
                    if (foundCount != uc7Order.size()) {
                        return Boolean.FALSE;
                    }
                    int nextUC7Index = 0;
                    for (int i = 0; i < completeOrder.size(); i++) {
                        if (uc7Order.contains(completeOrder.get(i))) {
                            completeOrder.set(i, uc7Order.get(nextUC7Index));
                            nextUC7Index++;
                        }
                    }
                    businessFacade.saveQuestionOrder(chapterId, completeOrder);
                    return Boolean.TRUE;
                },
                saved -> {
                    if (!saved) {
                        showError("سوالات کی موجودہ ترتیب حاصل نہیں ہو سکی۔");
                        return;
                    }
                    orderChanged = false;
                    if (refreshAfterSave) {
                        refreshTable();
                    }
                    updateButtons();
                    JOptionPane.showMessageDialog(this, "سوالات کی ترتیب کامیابی سے محفوظ ہو گئی۔");
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));

        return true;
    }


    private void configureActions() {

        addButton.addActionListener(e -> handleAdd());

        editButton.addActionListener(e -> handleEdit());

        deleteButton.addActionListener(e -> handleDelete());

        clearButton.addActionListener(e -> {
            questionTable.clearSelection();
            clearFields();
            updateButtons();
        });
        moveUpButton.addActionListener(e -> moveSelectedQuestion(-1));

        moveDownButton.addActionListener(e -> moveSelectedQuestion(1));

        saveOrderButton.addActionListener(e ->  handleSaveOrder(getSelectedChapter(), true));
    }

    private void loadChapters() {

            loadingChapters = true;

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addButton, editButton, deleteButton, moveUpButton, moveDownButton, saveOrderButton),
                () -> businessFacade.listChapters(),
                chapters -> {
                    try {
                        DefaultComboBoxModel<UC1ChapterDTO> model = new DefaultComboBoxModel<UC1ChapterDTO>();
                        for (UC1ChapterDTO chapter : chapters) {
                            model.addElement(chapter);
                        }
                        chapterBox.setModel(model);
                        chapterBox.setRenderer(new javax.swing.DefaultListCellRenderer() {
                            @Override
                            public java.awt.Component getListCellRendererComponent(
                                    JList<?> list, Object value, int index,
                                    boolean selected, boolean focused) {
                                super.getListCellRendererComponent(list, value, index, selected, focused);
                                if (value instanceof UC1ChapterDTO) {
                                    UC1ChapterDTO chapter = (UC1ChapterDTO) value;
                                    setText(chapter.getId() + " - " + chapter.getTitle());
                                }
                                return this;
                            }
                        });
                    } finally {
                        loadingChapters = false;
                    }
                    refreshTable();
                    lastSelectedChapter = getSelectedChapter();
                    updateButtons();
                },
                ex -> {
                    loadingChapters = false;
                    updateButtons();
                    RemoteFailurePresenter.handle(this, ex, businessFacade, this::loadChapters);
                });
    }

    private void refreshTable() {

        tableModel.setRowCount(0);

        UC1ChapterDTO chapter = getSelectedChapter();

        if (chapter == null) {
            sentenceCompletionEnabled = false;
            updateButtons();
            return;
        }

        final int chapterId = chapter.getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addButton, editButton, deleteButton, moveUpButton, moveDownButton, saveOrderButton),
                () -> {
                    boolean enabled = businessFacade.isSentenceCompletionEnabled(chapterId);
                    List<UC7SentenceCompletionQuestionDTO> questions =
                            businessFacade.listSentenceCompletionQuestions(chapterId);
                    return new Object[] { Boolean.valueOf(enabled), questions };
                },
                data -> {
                    sentenceCompletionEnabled = ((Boolean) data[0]).booleanValue();
                    @SuppressWarnings("unchecked")
                    List<UC7SentenceCompletionQuestionDTO> questions =
                            (List<UC7SentenceCompletionQuestionDTO>) data[1];
                    for (UC7SentenceCompletionQuestionDTO question : questions) {
                        tableModel.addRow(new Object[]{
                                question.getQuestionId(),
                                question.getIncompleteSentence(),
                                question.getModelCompletion(),
                                question.getAlternatives().size()
                        });
                    }
                    updateButtons();
                },
                ex -> {
                    sentenceCompletionEnabled = false;
                    updateButtons();
                    RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable);
                });
    }

    private void handleAdd() {
        if (!resolvePendingOrder()) {
            return;
        }

        UC1ChapterDTO chapter = getSelectedChapter();
        if (chapter == null) {
            return;
        }

        final UC7SentenceCompletionQuestionDTO question = createQuestion(0, chapter.getId());
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, sentenceField, modelAnswerField, alternativesArea,
                        addButton, editButton, deleteButton, moveUpButton, moveDownButton, saveOrderButton),
                () -> businessFacade.addSentenceCompletionQuestion(question),
                questionId -> {
                    refreshTable();
                    clearFields();
                    JOptionPane.showMessageDialog(this, "سوال کامیابی سے شامل ہو گیا۔ نمبر: " + questionId);
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }

    private void handleEdit() {
        if (!resolvePendingOrder()) {
            return;
        }

        final int questionId = getSelectedQuestionId();
        if (questionId <= 0) {
            showError("براہ کرم پہلے ایک سوال منتخب کریں۔");
            return;
        }

        UC1ChapterDTO chapter = getSelectedChapter();
        if (chapter == null) {
            return;
        }

        final int chapterId = chapter.getId();
        final String sentence = sentenceField.getText();
        final String modelCompletion = modelAnswerField.getText();
        final String alternativesText = alternativesArea.getText();

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, sentenceField, modelAnswerField, alternativesArea,
                        addButton, editButton, deleteButton, moveUpButton, moveDownButton, saveOrderButton),
                () -> {
                    UC7SentenceCompletionQuestionDTO existing =
                            businessFacade.getSentenceCompletionQuestion(questionId);
                    int displayOrder = existing != null ? existing.getDisplayOrder() : 0;
                    UC7SentenceCompletionQuestionDTO question = new UC7SentenceCompletionQuestionDTO(
                            questionId, chapterId, sentence, modelCompletion, displayOrder);
                    if (alternativesText != null && !alternativesText.trim().isEmpty()) {
                        String[] lines = alternativesText.split("\\r?\\n");
                        int order = 1;
                        for (String line : lines) {
                            question.addAlternative(new UC7UC8AcceptedAlternative(0, questionId, line, order++));
                        }
                    }
                    businessFacade.updateSentenceCompletionQuestion(question);
                    return null;
                },
                ignored -> {
                    refreshTable();
                    clearFields();
                    JOptionPane.showMessageDialog(this, "سوال کامیابی سے تبدیل ہو گیا۔");
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }

    private void handleDelete() {
        if (!resolvePendingOrder()) {
            return;
        }

        final int questionId = getSelectedQuestionId();
        if (questionId <= 0) {
            showError("براہ کرم پہلے ایک سوال منتخب کریں۔");
            return;
        }

        UC1ChapterDTO chapter = getSelectedChapter();
        if (chapter == null) {
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "کیا آپ واقعی اس سوال اور اس کے متبادل جوابات کو حذف کرنا چاہتے ہیں؟",
                "حذف کی تصدیق",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        final int chapterId = chapter.getId();
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, sentenceField, modelAnswerField, alternativesArea,
                        addButton, editButton, deleteButton, moveUpButton, moveDownButton, saveOrderButton),
                () -> {
                    businessFacade.deleteSentenceCompletionQuestion(chapterId, questionId, true);
                    return null;
                },
                ignored -> {
                    refreshTable();
                    clearFields();
                    JOptionPane.showMessageDialog(this, "سوال کامیابی سے حذف ہو گیا۔");
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }

    private UC7SentenceCompletionQuestionDTO createQuestion(
            int questionId,
            int chapterId) {

        String sentence = sentenceField.getText();
        String modelAnswer = modelAnswerField.getText();

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        questionId,
                        chapterId,
                        sentence,
                        modelAnswer,
                        0
                );

        List<UC7UC8AcceptedAlternative> alternatives =
                new ArrayList<UC7UC8AcceptedAlternative>();

        String text = alternativesArea.getText();

        if (text != null && !text.trim().isEmpty()) {

            String[] answers = text.split("\\r?\\n");

            for (int i = 0; i < answers.length; i++) {

                alternatives.add(
                        new UC7UC8AcceptedAlternative(
                                0,
                                questionId,
                                answers[i].trim(),
                                i + 1
                        )
                );
            }
        }

        question.setAlternatives(alternatives);

        return question;
    }

    private void prefillFieldsFromSelection() {

        int row = questionTable.getSelectedRow();

        if (row < 0) {
            return;
        }

        final int questionId = Integer.parseInt(
                tableModel.getValueAt(row, COL_ID).toString()
        );

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addButton, editButton, deleteButton, moveUpButton, moveDownButton, saveOrderButton),
                () -> businessFacade.getSentenceCompletionQuestion(questionId),
                question -> {
                    if (question == null) {
                        return;
                    }
                    sentenceField.setText(question.getIncompleteSentence());
                    modelAnswerField.setText(question.getModelCompletion());
                    StringBuilder alternatives = new StringBuilder();
                    for (UC7UC8AcceptedAlternative alternative : question.getAlternatives()) {
                        if (alternatives.length() > 0) {
                            alternatives.append("\n");
                        }
                        alternatives.append(alternative.getAnswerText());
                    }
                    alternativesArea.setText(alternatives.toString());
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }

    private int getSelectedQuestionId() {

        int row = questionTable.getSelectedRow();

        if (row < 0) {
            return -1;
        }

        return Integer.parseInt(
                tableModel.getValueAt(row, COL_ID).toString()
        );
    }

    private UC1ChapterDTO getSelectedChapter() {

        UC1ChapterDTO chapter =
                (UC1ChapterDTO) chapterBox.getSelectedItem();

        if (chapter == null) {
            showError("براہ کرم پہلے ایک باب منتخب کریں۔");
        }

        return chapter;
    }

    private void clearFields() {

        sentenceField.setText("");
        modelAnswerField.setText("");
        alternativesArea.setText("");
    }

    private void updateButtons() {

        boolean hasChapter =
                chapterBox != null
                && chapterBox.getSelectedItem() != null;

        int selectedRow = questionTable.getSelectedRow();

        boolean hasSelection = selectedRow >= 0;

        addButton.setEnabled(
                hasChapter && sentenceCompletionEnabled
        );

        editButton.setEnabled(
                hasChapter && hasSelection && sentenceCompletionEnabled
        );
        deleteButton.setEnabled(hasChapter && hasSelection);

        moveUpButton.setEnabled(
                hasChapter && hasSelection && selectedRow > 0
        );

        moveDownButton.setEnabled(
                hasChapter
                && hasSelection
                && selectedRow < tableModel.getRowCount() - 1
        );

        saveOrderButton.setEnabled(
                hasChapter
                && tableModel.getRowCount() > 1
                && orderChanged
        );
    }

    private void showError(RuntimeException ex) {

        String message;

        if (ex instanceof RemoteAccessException) {

            message = ex.getMessage();

        } else {

            message = "عمل مکمل نہیں ہو سکا۔ دوبارہ کوشش کریں۔";
        }

        showError(message);
    }

    @Override
    public void update(Observable subject) {

        if (SwingUtilities.isEventDispatchThread()) {
            loadChapters();
        } else {
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    loadChapters();
                }
            });
        }
    }

private boolean resolvePendingOrder() {

    if (!orderChanged) {
        return true;
    }

    Object[] options = {
            "Save",
            "Discard",
            "Cancel"
    };

    int choice = JOptionPane.showOptionDialog(
            this,
            "Aap ne questions ki ordering change ki hai, lekin abhi save nahi ki.\n"
                    + "Aap kya karna chahte hain?",
            "Unsaved Ordering",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.WARNING_MESSAGE,
            null,
            options,
            options[0]
    );

    // Save current chapter ordering.
    if (choice == 0) {
        return handleSaveOrder(lastSelectedChapter, false);
    }

    // Discard local ordering.
    if (choice == 1) {
        orderChanged = false;
        return true;
    }

    // Cancel operation.
    return false;
}



    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "خرابی",
                JOptionPane.ERROR_MESSAGE
        );
    }
}