package edu.persianlearningapp.presentation;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.UC6MatchingPair;
import edu.persianlearningapp.DTO.UC6VocabularyMatchingQuestion;
import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.dao.DataAccessException;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

public class UC6VocabularyMatchingUI extends JPanel {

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
    private static final String LBL_SAVE        = "محفوظ کریں";
    private static final String LBL_CANCEL      = "منسوخ کریں";
    private static final String LBL_PROMPT      = "ہدایت:";
    private static final String LBL_ADD_PAIR    = "جوڑا شامل کریں";
    private static final String LBL_REMOVE_PAIR = "جوڑا ہٹائیں";
    private static final String LBL_UP          = "اوپر";
    private static final String LBL_DOWN        = "نیچے";
    private static final String TITLE_ADD_FORM  = "نیا سوال شامل کریں";
    private static final String MSG_NO_CHAPTER  =
            "براہ کرم پہلے ایک باب منتخب کریں۔";
    private static final String MSG_NO_PAIR_SELECTED =
            "براہ کرم پہلے ایک جوڑا منتخب کریں۔";	

    private final IBusinessFacade businessFacade;
    private final JComboBox<ChapterDTO> chapterBox;
    private boolean loadingChapters = false;

    private final DefaultTableModel questionModel;
    private final DefaultTableModel pairModel;
    private final JTable questionTable;
    private final JTable pairTable;
    private final Font rtlFont;

    private List<UC6VocabularyMatchingQuestion> currentQuestions =
            new ArrayList<UC6VocabularyMatchingQuestion>();

    public UC6VocabularyMatchingUI(IBusinessFacade businessFacade) {
        this.businessFacade = businessFacade;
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

        loadChapters();
    }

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

    private JComboBox<ChapterDTO> buildChapterBox() {
        JComboBox<ChapterDTO> box = new JComboBox<ChapterDTO>();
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
                if (value instanceof ChapterDTO) {
                    ChapterDTO c = (ChapterDTO) value;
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

    private void loadChapters() {
        int keepId = currentChapterId();
        loadingChapters = true;
        try {
            chapterBox.removeAllItems();
            for (ChapterDTO c : businessFacade.listChapters()) {
                chapterBox.addItem(c);
            }
            for (int i = 0; i < chapterBox.getItemCount(); i++) {
                if (chapterBox.getItemAt(i).getId() == keepId) {
                    chapterBox.setSelectedIndex(i);
                    break;
                }
            }
        } catch (BusinessException ex) {
            showError(ex.getMessage());
        } catch (DataAccessException ex) {
            showError(MSG_DB_ERROR);
        } finally {
            loadingChapters = false;
        }
        refreshTable();
    }

    private void refreshTable() {
        int chapterId = currentChapterId();

        questionModel.setRowCount(0);
        pairModel.setRowCount(0);
        currentQuestions = new ArrayList<UC6VocabularyMatchingQuestion>();
        if (chapterId <= 0) {
            return;
        }

        try {
            currentQuestions = businessFacade.listVocabularyMatchingQuestions(chapterId);
            for (UC6VocabularyMatchingQuestion q : currentQuestions) {
                questionModel.addRow(new Object[]{
                    q.getQuestionId(),
                    q.getDisplayOrder(),
                    q.getPrompt(),
                    q.getPairs().size()
                });
            }
        } catch (BusinessException ex) {
            showError(ex.getMessage());
        } catch (DataAccessException ex) {
            showError(MSG_DB_ERROR);
        }
    }

    private void showPairsOfSelection() {
        pairModel.setRowCount(0);
        int row = questionTable.getSelectedRow();
        if (row < 0 || row >= currentQuestions.size()) {
            return;
        }
        for (UC6MatchingPair pair : currentQuestions.get(row).getPairs()) {
            pairModel.addRow(new Object[]{
                pair.getLeftText(),
                pair.getRightText()
            });
        }
    }
    private JPanel buildSouthPanel() {
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        south.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);

        JButton addBtn = new JButton(LBL_ADD);
        addBtn.setFont(rtlFont);
        addBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleAdd();
            }
        });
        south.add(addBtn);
        return south;
    }

    private void handleAdd() {
        int chapterId = currentChapterId();
        if (chapterId <= 0) {
            showError(MSG_NO_CHAPTER);
            return;
        }
        showQuestionForm(chapterId);
    }

    private void showQuestionForm(final int chapterId) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        final JDialog dialog = new JDialog(owner, TITLE_ADD_FORM,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(6, 6));
        ((JComponent) dialog.getContentPane())
                .setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- prompt row ---
        JLabel promptLabel = new JLabel(LBL_PROMPT);
        promptLabel.setFont(rtlFont);
        final JTextField promptField = new JTextField(30);
        promptField.setFont(rtlFont);
        promptField.setHorizontalAlignment(SwingConstants.RIGHT);

        JPanel promptRow = new JPanel(new BorderLayout(6, 0));
        promptRow.add(promptLabel, BorderLayout.LINE_START);
        promptRow.add(promptField, BorderLayout.CENTER);
        dialog.add(promptRow, BorderLayout.NORTH);

        // --- editable pairs table (starts with two empty rows) ---
        final DefaultTableModel formModel = new DefaultTableModel(
                new Object[]{HDR_LEFT, HDR_RIGHT}, 0);
        formModel.addRow(new Object[]{"", ""});
        formModel.addRow(new Object[]{"", ""});

        final JTable formTable = new JTable(formModel);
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
        JButton saveBtn = new JButton(LBL_SAVE);
        JButton cancelBtn = new JButton(LBL_CANCEL);
        JButton[] all = {addPairBtn, removePairBtn, upBtn, downBtn, saveBtn, cancelBtn};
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

        saveBtn.addActionListener(e -> {
            stopEditing(formTable);
            List<UC6MatchingPair> pairs = new ArrayList<UC6MatchingPair>();
            for (int i = 0; i < formModel.getRowCount(); i++) {
                pairs.add(new UC6MatchingPair(0,
                        cellText(formModel, i, 0),
                        cellText(formModel, i, 1),
                        i + 1));
            }
            try {
                businessFacade.addVocabularyMatchingQuestion(
                        chapterId, promptField.getText(), pairs);
                dialog.dispose();
                refreshTable();
            } catch (BusinessException ex) {
                showError(dialog, ex.getMessage());
            } catch (DataAccessException ex) {
                showError(dialog, MSG_DB_ERROR);
            }
        });

        cancelBtn.addActionListener(e -> dialog.dispose());

        JPanel pairButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pairButtons.add(addPairBtn);
        pairButtons.add(removePairBtn);
        pairButtons.add(upBtn);
        pairButtons.add(downBtn);

        JPanel saveButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        saveButtons.add(saveBtn);
        saveButtons.add(cancelBtn);

        JPanel south = new JPanel(new GridLayout(2, 1));
        south.add(pairButtons);
        south.add(saveButtons);
        dialog.add(south, BorderLayout.SOUTH);

        dialog.applyComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        dialog.setSize(1000, 650);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private static void stopEditing(JTable table) {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    private static String cellText(DefaultTableModel model, int row, int col) {
        Object value = model.getValueAt(row, col);
        return (value == null) ? "" : value.toString();
    }

    private int currentChapterId() {
        ChapterDTO c = (ChapterDTO) chapterBox.getSelectedItem();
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