
package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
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

import edu.persianlearningapp.DTO.AcceptedAlternative;
import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.UC7SentenceCompletionBO;
import edu.persianlearningapp.dao.DataAccessException;

public class UC7SentenceCompletionUI extends JPanel implements Observer{

    private static final int COL_ID = 0;
    private static final int COL_SENTENCE = 1;
    private static final int COL_MODEL = 2;
    private static final int COL_ALTERNATIVES = 3;
    
    private final IBusinessFacade businessFacade;
    private final UC7SentenceCompletionBO sentenceCompletionBO;
    private ChapterDTO lastSelectedChapter;
    private final JComboBox<ChapterDTO> chapterBox;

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
            IBusinessFacade businessFacade,
            UC7SentenceCompletionBO sentenceCompletionBO,
            LearningEventSource eventSource) {

        this.businessFacade = businessFacade;
        this.sentenceCompletionBO = sentenceCompletionBO;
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

        chapterBox = new JComboBox<ChapterDTO>();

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

            ChapterDTO selectedChapter = getSelectedChapter();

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
            ChapterDTO chapter,
            boolean refreshAfterSave) {

        if (chapter == null) {
            return false;
        }

        try {

            List<Integer> completeOrder =
                    new ArrayList<Integer>(
                            businessFacade.getQuestionOrder(chapter.getId())
                    );

            List<Integer> uc7Order = new ArrayList<Integer>();

            for (int row = 0; row < tableModel.getRowCount(); row++) {

                int questionId = Integer.parseInt(
                        tableModel.getValueAt(row, COL_ID).toString()
                );

                uc7Order.add(questionId);
            }

            int foundCount = 0;

            for (Integer id : completeOrder) {
                if (uc7Order.contains(id)) {
                    foundCount++;
                }
            }

            if (foundCount != uc7Order.size()) {
                showError("سوالات کی موجودہ ترتیب حاصل نہیں ہو سکی۔");
                return false;
            }

            int nextUC7Index = 0;

            for (int i = 0; i < completeOrder.size(); i++) {

                if (uc7Order.contains(completeOrder.get(i))) {

                    completeOrder.set(i, uc7Order.get(nextUC7Index));
                    nextUC7Index++;
                }
            }

            businessFacade.saveQuestionOrder(
                    chapter.getId(),
                    completeOrder
            );

            orderChanged = false;

            if (refreshAfterSave) {
                refreshTable();
            }

            updateButtons();

            JOptionPane.showMessageDialog(
                    this,
                    "سوالات کی ترتیب کامیابی سے محفوظ ہو گئی۔"
            );

            return true;

        } catch (RuntimeException ex) {

            showError(ex);
            return false;
        }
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

        try {

            loadingChapters = true;

            DefaultComboBoxModel<ChapterDTO> model =
                    new DefaultComboBoxModel<ChapterDTO>();

            List<ChapterDTO> chapters =
                    businessFacade.listChapters();

            for (ChapterDTO chapter : chapters) {
                model.addElement(chapter);
            }

            chapterBox.setModel(model);

            chapterBox.setRenderer(
                    new javax.swing.DefaultListCellRenderer() {

                        @Override
                        public java.awt.Component
                        getListCellRendererComponent(
                                JList<?> list,
                                Object value,
                                int index,
                                boolean selected,
                                boolean focused) {

                            super.getListCellRendererComponent(
                                    list,
                                    value,
                                    index,
                                    selected,
                                    focused
                            );

                            if (value instanceof ChapterDTO) {

                                ChapterDTO chapter =
                                        (ChapterDTO) value;

                                setText(
                                        chapter.getId()
                                        + " - "
                                        + chapter.getTitle()
                                );
                            }

                            return this;
                        }
                    }
            );

        } catch (RuntimeException ex) {

            showError(ex);

        } finally {

            loadingChapters = false;
        }

        refreshTable();
        lastSelectedChapter = getSelectedChapter();
        updateButtons();
    }

    private void refreshTable() {

        tableModel.setRowCount(0);

        ChapterDTO chapter = getSelectedChapter();

        if (chapter == null) {
            sentenceCompletionEnabled = false;
            updateButtons();
            return;
        }

        try {

            sentenceCompletionEnabled =
                    sentenceCompletionBO.isSentenceCompletionEnabled(
                            chapter.getId()
                    );

            List<UC7SentenceCompletionQuestionDTO> questions =
                    sentenceCompletionBO.listQuestions(chapter.getId());

            for (UC7SentenceCompletionQuestionDTO question : questions) {

                tableModel.addRow(new Object[]{
                        question.getQuestionId(),
                        question.getIncompleteSentence(),
                        question.getModelCompletion(),
                        question.getAlternatives().size()
                });
            }

        } catch (RuntimeException ex) {

            sentenceCompletionEnabled = false;
            showError(ex);
        }

        updateButtons();
    }

    private void handleAdd() {


    	    if (!resolvePendingOrder()) {
    	        return;
    	    }

    	    ChapterDTO chapter = getSelectedChapter();

        if (chapter == null) {
            return;
        }

        try {

            UC7SentenceCompletionQuestionDTO question =
                    createQuestion(0, chapter.getId());

            int questionId =
                    sentenceCompletionBO.addQuestion(question);

            refreshTable();
            clearFields();

            JOptionPane.showMessageDialog(
                    this,
                    "سوال کامیابی سے شامل ہو گیا۔ نمبر: " + questionId
            );

        } catch (RuntimeException ex) {

            showError(ex);
        }
    }

    private void handleEdit() {

    	if (!resolvePendingOrder()) {
            return;
        }
    	
        int questionId = getSelectedQuestionId();

        if (questionId <= 0) {
            showError("براہ کرم پہلے ایک سوال منتخب کریں۔");
            return;
        }

        ChapterDTO chapter = getSelectedChapter();

        if (chapter == null) {
            return;
        }

        try {

            UC7SentenceCompletionQuestionDTO question =
                    createQuestion(questionId, chapter.getId());

            sentenceCompletionBO.updateQuestion(question);

            refreshTable();
            clearFields();

            JOptionPane.showMessageDialog(
                    this,
                    "سوال کامیابی سے تبدیل ہو گیا۔"
            );

        } catch (RuntimeException ex) {

            showError(ex);
        }
    }

    private void handleDelete() {
    	if (!resolvePendingOrder()) {
            return;
        }

        int questionId = getSelectedQuestionId();

        if (questionId <= 0) {
            showError("براہ کرم پہلے ایک سوال منتخب کریں۔");
            return;
        }

        ChapterDTO chapter = getSelectedChapter();

        if (chapter == null) {
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "کیا آپ واقعی اس سوال اور اس کے متبادل جوابات کو حذف کرنا چاہتے ہیں؟",
                "حذف کی تصدیق",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            sentenceCompletionBO.deleteQuestion(
                    chapter.getId(),
                    questionId,
                    true
            );

            refreshTable();
            clearFields();

            JOptionPane.showMessageDialog(
                    this,
                    "سوال کامیابی سے حذف ہو گیا۔"
            );

        } catch (RuntimeException ex) {

            showError(ex);
        }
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
                        questionId == 0 ? 0 : getSelectedDisplayOrder()
                );

        List<AcceptedAlternative> alternatives =
                new ArrayList<AcceptedAlternative>();

        String text = alternativesArea.getText();

        if (text != null && !text.trim().isEmpty()) {

            String[] answers = text.split("\\r?\\n");

            for (int i = 0; i < answers.length; i++) {

                alternatives.add(
                        new AcceptedAlternative(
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

        int questionId = Integer.parseInt(
                tableModel.getValueAt(row, COL_ID).toString()
        );

        try {

            UC7SentenceCompletionQuestionDTO question =
                    sentenceCompletionBO.getQuestion(questionId);

            sentenceField.setText(
                    question.getIncompleteSentence()
            );

            modelAnswerField.setText(
                    question.getModelCompletion()
            );

            StringBuilder alternatives = new StringBuilder();

            for (AcceptedAlternative alternative :
                    question.getAlternatives()) {

                if (alternatives.length() > 0) {
                    alternatives.append("\n");
                }

                alternatives.append(alternative.getAnswerText());
            }

            alternativesArea.setText(alternatives.toString());

        } catch (RuntimeException ex) {

            showError(ex);
        }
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

    private int getSelectedDisplayOrder() {

        int row = questionTable.getSelectedRow();

        if (row < 0) {
            return 0;
        }

        int questionId = getSelectedQuestionId();

        UC7SentenceCompletionQuestionDTO question =
                sentenceCompletionBO.getQuestion(questionId);

        return question.getDisplayOrder();
    }

    private ChapterDTO getSelectedChapter() {

        ChapterDTO chapter =
                (ChapterDTO) chapterBox.getSelectedItem();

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

        if (ex instanceof BusinessException
                || ex instanceof DataAccessException) {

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
