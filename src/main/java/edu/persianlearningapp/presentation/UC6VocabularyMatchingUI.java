package edu.persianlearningapp.presentation;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
public class UC6VocabularyMatchingUI extends JPanel implements Observer {
    private static final long serialVersionUID = 1L;

    private static final int COL_QUESTION_ID = 0;  // hidden column
    private static final int COL_ORDER       = 1;
    private static final int COL_PROMPT      = 2;
    private static final int COL_PAIR_COUNT  = 3;

    private static final String HDR_ID         = "نمبر";
    private static final String HDR_ORDER      = "ترتیب";
    private static final String HDR_PROMPT     = "ہدایت";
    private static final String HDR_PAIR_COUNT = "جوڑوں کی تعداد";
    private static final String HDR_LEFT       = "بائیں طرف";
    private static final String HDR_RIGHT      = "دائیں طرف";

    private static final String TITLE_SCREEN = "الفاظ کے ملاپ کے سوالات کا انتظام";
    private static final String LBL_CHAPTER  = "باب نمبر:";
    private static final String LBL_REFRESH  = "تازہ کریں";
    private static final String LBL_PAIRS    = "منتخب سوال کے جوڑے";
    private static final String TITLE_ERROR  = "خرابی";
    private static final String MSG_DB_ERROR =
            "ڈیٹا بیس میں خرابی ہے۔ براہ کرم دوبارہ کوشش کریں۔";
    private static final String LBL_ADD         = "اضافہ کریں";
    private static final String LBL_EDIT        = "ترمیم کریں";
    private static final String LBL_DELETE      = "حذف کریں";
    private static final String LBL_SAVE        = "محفوظ کریں";
    private static final String LBL_CANCEL      = "منسوخ کریں";
    private static final String LBL_PROMPT      = "ہدایت:";
    private static final String LBL_ADD_PAIR    = "جوڑا شامل کریں";
    private static final String LBL_REMOVE_PAIR = "جوڑا ہٹائیں";
    private static final String LBL_UP          = "اوپر";
    private static final String LBL_DOWN        = "نیچے";
    private static final String LBL_FROM_GLOSSARY = "لغت سے منتخب کریں";
    private static final String TITLE_ADD_FORM  = "نیا سوال شامل کریں";
    private static final String TITLE_EDIT_FORM = "سوال میں ترمیم کریں";
    private static final String TITLE_GLOSSARY  = "لغت سے لفظ منتخب کریں";
    private static final String TITLE_CONFIRM_DELETE = "حذف کی تصدیق";
    private static final String MSG_NO_CHAPTER  =
            "براہ کرم پہلے ایک باب منتخب کریں۔";
    private static final String MSG_NO_PAIR_SELECTED =
            "براہ کرم پہلے ایک جوڑا منتخب کریں۔";
    private static final String MSG_NO_SELECTION =
            "براہ کرم پہلے ایک سوال منتخب کریں۔";
    private static final String MSG_NO_GLOSSARY =
            "اس باب کی لغت میں کوئی اندراج موجود نہیں۔";

    private final IClientBusinessFacade businessFacade;
    private final LearningEventSource events;
    private final JComboBox<UC1ChapterDTO> chapterBox;
    private boolean loadingChapters = false;

    private final DefaultTableModel questionModel;
    private final DefaultTableModel pairModel;
    private final JTable questionTable;
    private final JTable pairTable;
    private final Font rtlFont;

    private JButton addBtn;
    private JButton editBtn;
    private JButton deleteBtn;
    private JButton questionUpBtn;
    private JButton questionDownBtn;

    private List<UC6VocabularyMatchingQuestionDTO> currentQuestions =
            new ArrayList<UC6VocabularyMatchingQuestionDTO>();

    public UC6VocabularyMatchingUI(IClientBusinessFacade businessFacade,
            LearningEventSource events) {
        this.businessFacade = businessFacade;
        this.events = events;
        this.rtlFont = new Font("Arial", Font.PLAIN, 30);

        questionModel = new DefaultTableModel(
                new Object[]{HDR_ID, HDR_ORDER, HDR_PROMPT, HDR_PAIR_COUNT}, 0) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        pairModel = new DefaultTableModel(
                new Object[]{HDR_LEFT, HDR_RIGHT}, 0) {
            private static final long serialVersionUID = 1L;
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        questionTable = buildQuestionTable();
        pairTable = buildPairTable();
        chapterBox = buildChapterBox();

        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildNorthPanel(), BorderLayout.NORTH);
        add(buildCenterPanel(), BorderLayout.CENTER);
        add(buildSouthPanel(), BorderLayout.SOUTH);

        updateButtons();
        loadChapters();
        updateButtons();
        loadChapters();
        events.addObserver(this);
    }
    /**
     * Observer: called when another screen publishes an event (for example a
     * chapter was created, renamed or deleted). The chapter list and the
     * question table reload by themselves, and the selected question stays
     * selected if it still exists.
     */
    @Override
    public void update(Observable subject) {
        if (subject != events) {
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                UC6VocabularyMatchingQuestionDTO selected = selectedQuestion();
                int keepQuestionId = (selected == null) ? -1 : selected.getQuestionId();
                loadChapters();
                for (int i = 0; i < currentQuestions.size(); i++) {
                    if (currentQuestions.get(i).getQuestionId() == keepQuestionId) {
                        questionTable.setRowSelectionInterval(i, i);
                        break;
                    }
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    private JPanel buildNorthPanel() {
        JPanel north = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        north.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JLabel chapLabel = new JLabel(LBL_CHAPTER);
        chapLabel.setFont(rtlFont);
        chapLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JButton refreshBtn = new JButton(LBL_REFRESH);
        refreshBtn.setFont(rtlFont);
        refreshBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                loadChapters();
            }
        });

        north.add(chapLabel);
        north.add(chapterBox);
        north.add(refreshBtn);

        JLabel title = new JLabel(TITLE_SCREEN, SwingConstants.CENTER);
        title.setFont(rtlFont);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(title, BorderLayout.NORTH);
        wrapper.add(north, BorderLayout.CENTER);
        return wrapper;
    }

    private JSplitPane buildCenterPanel() {
        JPanel pairsPanel = new JPanel(new BorderLayout(0, 4));
        JLabel pairsTitle = new JLabel(LBL_PAIRS, SwingConstants.CENTER);
        pairsTitle.setFont(rtlFont);
        pairsPanel.add(pairsTitle, BorderLayout.NORTH);
        pairsPanel.add(new JScrollPane(pairTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(questionTable), pairsPanel);
        split.setResizeWeight(0.5);
        return split;
    }

    private JPanel buildSouthPanel() {
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        south.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        addBtn = newButton(LBL_ADD);
        editBtn = newButton(LBL_EDIT);
        deleteBtn = newButton(LBL_DELETE);
        questionUpBtn = newButton(LBL_UP);
        questionDownBtn = newButton(LBL_DOWN);

        addBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleAdd();
            }
        });
        editBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleEdit();
            }
        });
        deleteBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleDelete();
            }
        });
        questionUpBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleMove(-1);
            }
        });
        questionDownBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleMove(1);
            }
        });

        south.add(addBtn);
        south.add(editBtn);
        south.add(deleteBtn);
        south.add(questionUpBtn);
        south.add(questionDownBtn);
        return south;
    }

    private JButton newButton(String text) {
        JButton b = new JButton(text);
        b.setFont(rtlFont);
        return b;
    }

    private JTable buildQuestionTable() {
        JTable table = new JTable(questionModel);
        table.setFont(rtlFont);
        table.setRowHeight(45);
        table.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getTableHeader().setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getTableHeader().setFont(rtlFont);

        table.getColumnModel().getColumn(COL_QUESTION_ID).setMinWidth(0);
        table.getColumnModel().getColumn(COL_QUESTION_ID).setMaxWidth(0);
        table.getColumnModel().getColumn(COL_QUESTION_ID).setWidth(0);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showPairsOfSelection();
                updateButtons();
            }
        });

        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(COL_ORDER).setCellRenderer(center);
        table.getColumnModel().getColumn(COL_PROMPT).setCellRenderer(center);
        table.getColumnModel().getColumn(COL_PAIR_COUNT).setCellRenderer(center);
        return table;
    }

    private JTable buildPairTable() {
        JTable table = new JTable(pairModel);
        table.setFont(rtlFont);
        table.setRowHeight(45);
        table.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getTableHeader().setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getTableHeader().setFont(rtlFont);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(center);
        table.getColumnModel().getColumn(1).setCellRenderer(center);
        return table;
    }

    private JComboBox<UC1ChapterDTO> buildChapterBox() {
        JComboBox<UC1ChapterDTO> box = new JComboBox<UC1ChapterDTO>();
        box.setFont(rtlFont);
        box.setEditable(false);
        box.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        box.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                if (value instanceof UC1ChapterDTO) {
                    UC1ChapterDTO c = (UC1ChapterDTO) value;
                    label.setText(c.getId() + " - " + c.getTitle());
                }
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
                return label;
            }
        });

        box.addActionListener(e -> {
            if (!loadingChapters) {
                refreshTable();
            }
        });
        return box;
    }

    // ------------------------------------------------------------------
    // Loading data
    // ------------------------------------------------------------------

    private void loadChapters() {
        final int keepId = currentChapterId();
        loadingChapters = true;
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addBtn, editBtn, deleteBtn, questionUpBtn, questionDownBtn),
                () -> businessFacade.listChapters(),
                chapters -> {
                    try {
                        chapterBox.removeAllItems();
                        for (UC1ChapterDTO c : chapters) {
                            chapterBox.addItem(c);
                        }
                        for (int i = 0; i < chapterBox.getItemCount(); i++) {
                            if (chapterBox.getItemAt(i).getId() == keepId) {
                                chapterBox.setSelectedIndex(i);
                                break;
                            }
                        }
                    } finally {
                        loadingChapters = false;
                    }
                    refreshTable();
                },
                ex -> {
                    loadingChapters = false;
                    RemoteFailurePresenter.handle(this, ex, businessFacade, this::loadChapters);
                });
    }

    private void refreshTable() {
        final int chapterId = currentChapterId();

        questionModel.setRowCount(0);
        pairModel.setRowCount(0);
        currentQuestions = new ArrayList<UC6VocabularyMatchingQuestionDTO>();
        if (chapterId <= 0) {
            updateButtons();
            return;
        }

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addBtn, editBtn, deleteBtn, questionUpBtn, questionDownBtn),
                () -> businessFacade.listVocabularyMatchingQuestions(chapterId),
                loaded -> {
                    currentQuestions = loaded;
                    for (UC6VocabularyMatchingQuestionDTO q : currentQuestions) {
                        questionModel.addRow(new Object[]{
                            q.getQuestionId(),
                            q.getDisplayOrder(),
                            q.getPrompt(),
                            q.getPairs().size()
                        });
                    }
                    updateButtons();
                },
                ex -> {
                    updateButtons();
                    RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable);
                });
    }

    private void showPairsOfSelection() {
        pairModel.setRowCount(0);
        int row = questionTable.getSelectedRow();
        if (row < 0 || row >= currentQuestions.size()) {
            return;
        }
        for (UC6MatchingPairDTO pair : currentQuestions.get(row).getPairs()) {
            pairModel.addRow(new Object[]{
                pair.getLeftText(),
                pair.getRightText()
            });
        }
    }

    private void updateButtons() {
        if (addBtn == null) {
            return;
        }
        int row = questionTable.getSelectedRow();
        boolean hasRow = row >= 0 && row < currentQuestions.size();
        addBtn.setEnabled(currentChapterId() > 0);
        editBtn.setEnabled(hasRow);
        deleteBtn.setEnabled(hasRow);
        questionUpBtn.setEnabled(hasRow && row > 0);
        questionDownBtn.setEnabled(hasRow && row < currentQuestions.size() - 1);
    }

    private UC6VocabularyMatchingQuestionDTO selectedQuestion() {
        int row = questionTable.getSelectedRow();
        if (row < 0 || row >= currentQuestions.size()) {
            return null;
        }
        return currentQuestions.get(row);
    }

    // ------------------------------------------------------------------
    // Add / edit / delete / reorder questions
    // ------------------------------------------------------------------

    private void handleAdd() {
        int chapterId = currentChapterId();
        if (chapterId <= 0) {
            showError(MSG_NO_CHAPTER);
            return;
        }
        showQuestionForm(chapterId, null);
    }

    private void handleEdit() {
        int chapterId = currentChapterId();
        UC6VocabularyMatchingQuestionDTO selected = selectedQuestion();
        if (selected == null) {
            showError(MSG_NO_SELECTION);
            return;
        }
        showQuestionForm(chapterId, selected);
    }

    private void handleDelete() {
        int chapterId = currentChapterId();
        UC6VocabularyMatchingQuestionDTO selected = selectedQuestion();
        if (selected == null) {
            showError(MSG_NO_SELECTION);
            return;
        }

        int pairCount = selected.getPairs().size();
        JLabel message = new JLabel("<html><div style='text-align:right'>"
                + "کیا آپ واقعی اس سوال کو حذف کرنا چاہتے ہیں؟<br>"
                + "اس کے ساتھ اس کے " + pairCount
                + " جوڑے بھی حذف ہو جائیں گے۔</div></html>");
        message.setFont(rtlFont);
        message.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        Object[] options = {LBL_DELETE, LBL_CANCEL};
        int choice = JOptionPane.showOptionDialog(this, message,
                TITLE_CONFIRM_DELETE, JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        boolean confirmed = (choice == 0);
        if (!confirmed) {
            return;
        }

        final int questionId = selected.getQuestionId();
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addBtn, editBtn, deleteBtn, questionUpBtn, questionDownBtn),
                () -> {
                    businessFacade.deleteVocabularyMatchingQuestion(
                            chapterId, questionId, true);
                    return null;
                },
                ignored -> refreshTable(),
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }
    private void applyArabicOnlyFilter(JTextField field) {

        AbstractDocument doc =
                (AbstractDocument) field.getDocument();

        doc.setDocumentFilter(new DocumentFilter() {

            @Override
            public void insertString(FilterBypass fb, int offset,
                    String string, AttributeSet attr)
                    throws BadLocationException {

                if (isAllowedText(string)) {
                    super.insertString(fb, offset, string, attr);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset,
                    int length, String text, AttributeSet attrs)
                    throws BadLocationException {

                if (isAllowedText(text)) {
                    super.replace(fb, offset, length, text, attrs);
                }
            }

            private boolean isAllowedText(String text) {

                if (text == null) return true;

                for (int i = 0; i < text.length();) {

                    int cp = text.codePointAt(i);

                    if (Character.isLetter(cp) &&
                        Character.UnicodeScript.of(cp)
                        != Character.UnicodeScript.ARABIC) {
                        return false;
                    }

                    i += Character.charCount(cp);
                }

                return true;
            }
        });
    }
    /**
     * Move the selected question up (-1) or down (+1) among this type's
     * questions. The chapter-wide order (shared with other question types)
     * is read first and only the two neighbours swap places.
     */
    private void handleMove(int direction) {
        final int chapterId = currentChapterId();
        int row = questionTable.getSelectedRow();
        final int targetRow = row + direction;
        if (row < 0 || row >= currentQuestions.size()
                || targetRow < 0 || targetRow >= currentQuestions.size()) {
            return;
        }
        final int movingId = currentQuestions.get(row).getQuestionId();
        final int neighbourId = currentQuestions.get(targetRow).getQuestionId();

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addBtn, editBtn, deleteBtn, questionUpBtn, questionDownBtn),
                () -> {
                    List<Integer> order = new ArrayList<Integer>(businessFacade.getQuestionOrder(chapterId));
                    int movingIndex = order.indexOf(movingId);
                    int neighbourIndex = order.indexOf(neighbourId);
                    if (movingIndex < 0 || neighbourIndex < 0) {
                        return Boolean.FALSE;
                    }
                    order.set(movingIndex, neighbourId);
                    order.set(neighbourIndex, movingId);
                    businessFacade.saveQuestionOrder(chapterId, order);
                    return Boolean.TRUE;
                },
                saved -> refreshTable(),
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }

    // ------------------------------------------------------------------
    // Add / edit form
    // ------------------------------------------------------------------

    /** existing == null means a new question; otherwise edit that question. */
    private void showQuestionForm(final int chapterId,
            final UC6VocabularyMatchingQuestionDTO existing) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        final JDialog dialog = new JDialog(owner,
                existing == null ? TITLE_ADD_FORM : TITLE_EDIT_FORM,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(6, 6));
        ((JComponent) dialog.getContentPane())
                .setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- prompt row ---
        JLabel promptLabel = new JLabel(LBL_PROMPT);
        promptLabel.setFont(rtlFont);
        final JTextField promptField = new JTextField(30);
        promptField.setFont(rtlFont);
        applyArabicOnlyFilter(promptField);
        promptField.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel promptRow = new JPanel(new BorderLayout(6, 0));
        promptRow.add(promptLabel, BorderLayout.LINE_START);
        promptRow.add(promptField, BorderLayout.CENTER);
        dialog.add(promptRow, BorderLayout.NORTH);

        // --- editable pairs table ---
        final DefaultTableModel formModel = new DefaultTableModel(
                new Object[]{HDR_LEFT, HDR_RIGHT}, 0);
        if (existing == null) {
            formModel.addRow(new Object[]{"", ""});
            formModel.addRow(new Object[]{"", ""});
        } else {
            promptField.setText(existing.getPrompt());
            for (UC6MatchingPairDTO pair : existing.getPairs()) {
                formModel.addRow(new Object[]{pair.getLeftText(), pair.getRightText()});
            }
        }

        final JTable formTable = new JTable(formModel);

        JTextField cellField = new JTextField();
        cellField.setFont(rtlFont);
        applyArabicOnlyFilter(cellField);

        DefaultCellEditor cellEditor = new DefaultCellEditor(cellField);
        cellEditor.setClickCountToStart(1);

        formTable.setDefaultEditor(Object.class, cellEditor);

        formTable.setFont(rtlFont);
        formTable.setRowHeight(45);
        formTable.getTableHeader().setFont(rtlFont);
        formTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        dialog.add(new JScrollPane(formTable), BorderLayout.CENTER);

        // --- buttons ---
        JButton addPairBtn = new JButton(LBL_ADD_PAIR);
        JButton removePairBtn = new JButton(LBL_REMOVE_PAIR);
        JButton upBtn = new JButton(LBL_UP);
        JButton downBtn = new JButton(LBL_DOWN);
        JButton glossaryBtn = new JButton(LBL_FROM_GLOSSARY);
        JButton saveBtn = new JButton(LBL_SAVE);
        JButton cancelBtn = new JButton(LBL_CANCEL);
        JButton[] all = {addPairBtn, removePairBtn, upBtn, downBtn,
                glossaryBtn, saveBtn, cancelBtn};
        for (JButton b : all) {
            b.setFont(rtlFont);
        }

        addPairBtn.addActionListener(e -> {
            stopEditing(formTable);
            formModel.addRow(new Object[]{"", ""});
            int last = formModel.getRowCount() - 1;
            formTable.setRowSelectionInterval(last, last);
        });

        removePairBtn.addActionListener(e -> {
            stopEditing(formTable);
            int row = formTable.getSelectedRow();
            if (row < 0) {
                showError(dialog, MSG_NO_PAIR_SELECTED);
                return;
            }
            formModel.removeRow(row);
        });

        upBtn.addActionListener(e -> {
            stopEditing(formTable);
            int row = formTable.getSelectedRow();
            if (row > 0) {
                formModel.moveRow(row, row, row - 1);
                formTable.setRowSelectionInterval(row - 1, row - 1);
            }
        });

        downBtn.addActionListener(e -> {
            stopEditing(formTable);
            int row = formTable.getSelectedRow();
            if (row >= 0 && row < formModel.getRowCount() - 1) {
                formModel.moveRow(row, row, row + 1);
                formTable.setRowSelectionInterval(row + 1, row + 1);
            }
        });

        glossaryBtn.addActionListener(e -> {
            stopEditing(formTable);
            pickFromGlossary(dialog, chapterId, formModel);
        });

        saveBtn.addActionListener(e -> {
        	 if (!stopEditing(formTable)) {
        	        return;
        	    }
            stopEditing(formTable);
         // Validate question instruction
            if (!isArabicText(promptField.getText())) {
                showError(dialog, "براہ کرم ہدایت فارسی یا اردو میں لکھیں۔");
                return;
            }

            // Validate matching pairs
            for (int i = 0; i < formModel.getRowCount(); i++) {

                String left = cellText(formModel, i, 0);
                String right = cellText(formModel, i, 1);

                if (!isArabicText(left) || !isArabicText(right)) {
                    showError(dialog,
                        "براہ کرم تمام جوڑوں میں فارسی اور اردو الفاظ لکھیں۔");
                    return;
                }
            }
            List<UC6MatchingPairDTO> pairs = new ArrayList<UC6MatchingPairDTO>();
            for (int i = 0; i < formModel.getRowCount(); i++) {
                pairs.add(new UC6MatchingPairDTO(0,
                        cellText(formModel, i, 0),
                        cellText(formModel, i, 1),
                        i + 1));
            }
            final String promptText = promptField.getText();
            RemoteTask.run(
                    dialog,
                    Arrays.asList(saveBtn, cancelBtn, addPairBtn, removePairBtn, upBtn, downBtn, glossaryBtn),
                    () -> {
                        if (existing == null) {
                            businessFacade.addVocabularyMatchingQuestion(chapterId, promptText, pairs);
                        } else {
                            businessFacade.editVocabularyMatchingQuestion(
                                    chapterId, existing.getQuestionId(), promptText, pairs);
                        }
                        return null;
                    },
                    ignored -> {
                        dialog.dispose();
                        refreshTable();
                    },
                    ex -> RemoteFailurePresenter.handle(dialog, ex, businessFacade, () -> {
                        dialog.dispose();
                        refreshTable();
                    }));
        });

        cancelBtn.addActionListener(e -> dialog.dispose());

        JPanel pairButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pairButtons.add(addPairBtn);
        pairButtons.add(removePairBtn);
        pairButtons.add(upBtn);
        pairButtons.add(downBtn);
        pairButtons.add(glossaryBtn);

        JPanel saveButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        saveButtons.add(saveBtn);
        saveButtons.add(cancelBtn);

        JPanel south = new JPanel(new GridLayout(2, 1));
        south.add(pairButtons);
        south.add(saveButtons);
        dialog.add(south, BorderLayout.SOUTH);

        dialog.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        dialog.setSize(1100, 650);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /**
     * Optional (FR-VM-06): copy words from this chapter's glossary into the
     * pairs table. The glossary is only read, never changed.
     */
    private void pickFromGlossary(Component parent, int chapterId,
            DefaultTableModel formModel) {
        RemoteTask.run(
                parent,
                null,
                () -> businessFacade.listForAdmin(chapterId),
                entries -> showGlossaryPickerDialog(parent, formModel, entries),
                ex -> RemoteFailurePresenter.handle(parent, ex, businessFacade,
                        () -> pickFromGlossary(parent, chapterId, formModel)));
    }

    private void showGlossaryPickerDialog(Component parent,
            DefaultTableModel formModel, List<UC4GlossaryEntryDTO> entries) {
        if (entries == null || entries.isEmpty()) {
            showError(parent, MSG_NO_GLOSSARY);
            return;
        }

        DefaultListModel<String> listModel = new DefaultListModel<String>();
        for (UC4GlossaryEntryDTO entry : entries) {
            listModel.addElement(entry.getPersianWord() + "   —   "
                    + entry.getUrduMeaning());
        }
        JList<String> list = new JList<String>(listModel);
        list.setFont(rtlFont);
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        list.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(700, 300));
        scroll.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        Object[] options = {LBL_ADD_PAIR, LBL_CANCEL};
        int choice = JOptionPane.showOptionDialog(parent, scroll, TITLE_GLOSSARY,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]);
        if (choice != 0) {
            return;
        }
        for (int index : list.getSelectedIndices()) {
            UC4GlossaryEntryDTO entry = entries.get(index);
            int blankRow = firstBlankRow(formModel);
            if (blankRow >= 0) {
                formModel.setValueAt(entry.getPersianWord(), blankRow, 0);
                formModel.setValueAt(entry.getUrduMeaning(), blankRow, 1);
            } else {
                formModel.addRow(new Object[]{
                    entry.getPersianWord(), entry.getUrduMeaning()});
            }
        }
    }

    private static int firstBlankRow(DefaultTableModel model) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (cellText(model, i, 0).trim().isEmpty()
                    && cellText(model, i, 1).trim().isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    private static boolean stopEditing(JTable table) {
        if (table.isEditing()) {
            return table.getCellEditor().stopCellEditing();
        }
        return true;
    }
    private boolean isArabicText(String text) {

        if (text == null || text.trim().isEmpty()) {
            return false;
        }

        boolean hasArabicLetter = false;

        for (int i = 0; i < text.length();) {

            int cp = text.codePointAt(i);

            if (Character.isLetter(cp)) {

                if (Character.UnicodeScript.of(cp)
                        != Character.UnicodeScript.ARABIC) {
                    return false;
                }

                hasArabicLetter = true;
            }

            i += Character.charCount(cp);
        }

        return hasArabicLetter;
    }
    private static String cellText(DefaultTableModel model, int row, int col) {
        Object value = model.getValueAt(row, col);
        return (value == null) ? "" : value.toString();
    }

    private int currentChapterId() {
        UC1ChapterDTO c = (UC1ChapterDTO) chapterBox.getSelectedItem();
        if (c == null) {
            return -1;
        }
        return c.getId();
    }

    private void showError(String message) {
        showError(this, message);
    }

    private void showError(Component parent, String message) {
        JLabel label = new JLabel(message);
        label.setFont(rtlFont);
        label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        JOptionPane.showMessageDialog(parent, label, TITLE_ERROR,
                JOptionPane.ERROR_MESSAGE);
    }
}