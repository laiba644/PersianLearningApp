package edu.persianlearningapp.presentation;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Arrays;
import java.util.List;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import edu.persianlearningapp.DTO.LearningEventDTO;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
public class UC4GlossaryUI extends JPanel implements Observer {

    private static final int COL_ENTRY_ID     = 0;  // hidden column
    private static final int COL_PERSIAN_WORD = 1;
    private static final int COL_URDU_MEANING = 2;

    private static final String HDR_ID =
        "نمبر";

    private static final String HDR_PERSIAN =
        "فارسی لفظ";

    private static final String HDR_URDU =
        "اردو معنی";

    private static final String LBL_REFRESH =
        "تازہ کریں";

    private static final String LBL_ADD =
        "اضافہ کریں";

    private static final String LBL_EDIT =
        "ترمیم کریں";

    private static final String LBL_DELETE =
        "حذف کریں";

    private static final String LBL_CHAPTER =
        "باب نمبر:";

    private static final String LBL_PERSIAN_FIELD =
        "فارسی لفظ:";

    private static final String LBL_URDU_FIELD =
        "اردو معنی:";

    private static final String MSG_CONFIRM_DELETE =
        "کیا آپ واقعی اس "
        + "اندراج کو حذف "
        + "کرنا چاہتے ہیں؟";
    private static final String LBL_CANCEL = "منسوخ کریں";

    private static final String TITLE_CONFIRM_DELETE =
        "حذف کی تصدیق";

    private static final String MSG_NO_SELECTION =
        "براہ کرم پہلے ایک "
        + "اندراج منتخب کریں۔";

    private static final String TITLE_ERROR =
        "خرابی";
    private static final String MSG_DB_ERROR =
        "ڈیٹا بیس میں خرابی ہے۔ "
        + "براہ کرم دوبارہ کوشش کریں۔";
    
    private final IClientBusinessFacade businessFacade;
    private final LearningEventSource events;
    private final JComboBox<UC1ChapterDTO> chapterBox;

    private boolean loadingChapters = false;

    private final DefaultTableModel tableModel;

    private final JTable entryTable;

    private final JTextField persianField;

    private final JTextField urduField;

    private final Font rtlFont;
    private JButton addBtn;
    private JButton editBtn;     
    private JButton deleteBtn;   
    public UC4GlossaryUI(IClientBusinessFacade businessFacade, LearningEventSource events) {
        this.businessFacade = businessFacade;
        this.events = events;
        this.rtlFont    = resolveRtlFont();
        tableModel = new DefaultTableModel(
                new Object[]{HDR_ID, HDR_PERSIAN, HDR_URDU}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;   
            }
        };

        entryTable   = buildTable();
        persianField = buildRtlTextField(20);
        urduField    = buildRtlTextField(30);
        watchField(persianField);
        watchField(urduField);
        chapterBox = buildChapterBox();
        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildNorthPanel(),  BorderLayout.NORTH);
        add(new JScrollPane(entryTable), BorderLayout.CENTER);
        add(buildSouthPanel(), BorderLayout.SOUTH);
        updateButtons();
        loadChapters();
        events.addObserver(this);           // shared & glossary events
    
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
        JLabel title = new JLabel("لغت کا انتظام", SwingConstants.CENTER);
        title.setFont(rtlFont);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(title, BorderLayout.NORTH);
        wrapper.add(north, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildSouthPanel() {
        JPanel south = new JPanel(new GridBagLayout());
        south.setBorder(BorderFactory.createTitledBorder(""));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill   = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; c.weightx = 0;
        JLabel persianLabel = new JLabel(LBL_PERSIAN_FIELD);
        persianLabel.setFont(rtlFont);
        persianLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        south.add(persianLabel, c);

        c.gridx = 1; c.weightx = 1;
        south.add(persianField, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0;
        JLabel urduLabel = new JLabel(LBL_URDU_FIELD);
        urduLabel.setFont(rtlFont);
        urduLabel.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        south.add(urduLabel, c);

        c.gridx = 1; c.weightx = 1;
        south.add(urduField, c);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        addBtn = buildAddButton();
        buttonRow.add(addBtn);      
        editBtn = buildEditButton();
        deleteBtn = buildDeleteButton();
        buttonRow.add(editBtn);
        buttonRow.add(deleteBtn);

        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; c.weightx = 1;
        south.add(buttonRow, c);

        return south;
    }
    private JTable buildTable() {
        JTable table = new JTable(tableModel);
        table.setFont(rtlFont);
        table.setRowHeight(45);
        table.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getTableHeader().setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        table.getTableHeader().setFont(rtlFont);

        table.getColumnModel().getColumn(COL_ENTRY_ID).setMinWidth(0);
        table.getColumnModel().getColumn(COL_ENTRY_ID).setMaxWidth(0);
        table.getColumnModel().getColumn(COL_ENTRY_ID).setWidth(0);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                prefillFieldsFromSelection();
                updateButtons();
            }
        });
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(COL_PERSIAN_WORD).setCellRenderer(center);
        table.getColumnModel().getColumn(COL_URDU_MEANING).setCellRenderer(center);
        return table;
    }

    private JButton buildAddButton() {
        JButton btn = new JButton(LBL_ADD);
        btn.setFont(rtlFont);
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleAdd();
            }
        });
        return btn;
    }

    private JButton buildEditButton() {
        JButton btn = new JButton(LBL_EDIT);
        btn.setFont(rtlFont);
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleEdit();
            }
        });
        return btn;
    }

    private JButton buildDeleteButton() {
        JButton btn = new JButton(LBL_DELETE);
        btn.setFont(rtlFont);
        btn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleDelete();
            }
        });
        return btn;
    }
    private JComboBox<UC1ChapterDTO> buildChapterBox() {
        JComboBox<UC1ChapterDTO> box = new JComboBox<UC1ChapterDTO>();
        box.setFont(rtlFont);
        box.setEditable(false);
        box.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        box.setRenderer(new DefaultListCellRenderer() {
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

    private void loadChapters() {
        final int keepId = currentChapterId();
        loadingChapters = true;
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addBtn, editBtn, deleteBtn),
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

    private JTextField buildRtlTextField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(rtlFont);
        field.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        field.setHorizontalAlignment(SwingConstants.RIGHT);
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new NoLatinFilter());
        return field;
    }
    private void handleAdd() {
        final int chapterId = currentChapterId();
        final String persian = persianField.getText();
        final String urdu = urduField.getText();
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, persianField, urduField, addBtn, editBtn, deleteBtn),
                () -> businessFacade.addEntry(chapterId, persian, urdu),
                ignored -> {
                    clearFields();
                    refreshTable();
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }
    private void handleEdit() {
        int selectedRow = entryTable.getSelectedRow();
        if (selectedRow < 0) {
            showError(MSG_NO_SELECTION);
            return;
        }

        final int chapterId = currentChapterId();
        final int entryId   = (Integer) tableModel.getValueAt(selectedRow, COL_ENTRY_ID);
        final String persian = persianField.getText();
        final String urdu = urduField.getText();

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, persianField, urduField, addBtn, editBtn, deleteBtn),
                () -> {
                    businessFacade.editEntry(chapterId, entryId, persian, urdu);
                    return null;
                },
                ignored -> {
                    clearFields();
                    refreshTable();
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }
    private void handleDelete() {
        int selectedRow = entryTable.getSelectedRow();
        if (selectedRow < 0) {
            showError(MSG_NO_SELECTION);
            return;
        }

        final int chapterId = currentChapterId();
        final int entryId   = (Integer) tableModel.getValueAt(selectedRow, COL_ENTRY_ID);

        Object[] options = {LBL_DELETE, LBL_CANCEL};
        int choice = JOptionPane.showOptionDialog(
                this,
                MSG_CONFIRM_DELETE,
                TITLE_CONFIRM_DELETE,
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[1]);

        final boolean confirmed = (choice == 0);
        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, persianField, urduField, addBtn, editBtn, deleteBtn),
                () -> {
                    businessFacade.deleteEntry(chapterId, entryId, confirmed);
                    return null;
                },
                ignored -> {
                    if (confirmed) {
                        clearFields();
                    }
                    refreshTable();
                },
                ex -> RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable));
    }
    private void refreshTable() {
        final int chapterId = currentChapterId();
        tableModel.setRowCount(0);

        RemoteTask.run(
                this,
                Arrays.asList(chapterBox, addBtn, editBtn, deleteBtn),
                () -> businessFacade.listForAdmin(chapterId),
                entries -> {
                    for (UC4GlossaryEntryDTO entry : entries) {
                        tableModel.addRow(new Object[]{
                            entry.getId(),
                            entry.getPersianWord(),
                            entry.getUrduMeaning()
                        });
                    }
                    updateButtons();
                },
                ex -> {
                    updateButtons();
                    RemoteFailurePresenter.handle(this, ex, businessFacade, this::refreshTable);
                });
    }
    private void prefillFieldsFromSelection() {
        int row = entryTable.getSelectedRow();
        if (row >= 0) {
            Object word    = tableModel.getValueAt(row, COL_PERSIAN_WORD);
            Object meaning = tableModel.getValueAt(row, COL_URDU_MEANING);
            persianField.setText(word    == null ? "" : word.toString());
            urduField.setText(meaning == null ? "" : meaning.toString());
        }
    }

    private int currentChapterId() {
        UC1ChapterDTO c = (UC1ChapterDTO) chapterBox.getSelectedItem();
        if (c == null) {
            return -1;
        } else {
            return c.getId();
        }
    }
    private void clearFields() {
        persianField.setText("");
        urduField.setText("");
    }

    private void watchField(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { updateButtons(); }
            @Override public void removeUpdate(DocumentEvent e)  { updateButtons(); }
            @Override public void changedUpdate(DocumentEvent e) { updateButtons(); }
        });
    }
    private boolean hasText() {
        return !persianField.getText().trim().isEmpty()
            && !urduField.getText().trim().isEmpty();
    }
    private boolean selectionChanged() {
        int row = entryTable.getSelectedRow();
        if (row < 0) {
            return false;
        }
        String word    = String.valueOf(tableModel.getValueAt(row, COL_PERSIAN_WORD));
        String meaning = String.valueOf(tableModel.getValueAt(row, COL_URDU_MEANING));
        if (!persianField.getText().trim().equals(word)) {
            return true;
        }
        if (!urduField.getText().trim().equals(meaning)) {
            return true;
        }
        return false;
    }

    private void updateButtons() {
        if (addBtn == null || editBtn == null || deleteBtn == null) {
            return; 
        }
        boolean hasRow = entryTable.getSelectedRow() >= 0;
        addBtn.setEnabled(hasText());
        editBtn.setEnabled(hasRow && hasText() && selectionChanged());
        deleteBtn.setEnabled(hasRow);
    }
    @Override
    public void update(Observable subject) {
        if (subject == events) {
            // Shared event from another screen (e.g. a chapter was created,
            // renamed or deleted): reload the chapter list and the table.
            SwingUtilities.invokeLater(new Runnable() {
                @Override
                public void run() {
                    loadChapters();
                }
            });
            return;
        }
        LearningEventDTO event = ((LearningEventSource) subject).getLatestEvent();
        if (event == null || !event.getType().startsWith("GLOSSARY_")) {
            return;
        }
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                if (event.getChapterId() == currentChapterId()) {
                    refreshTable();
                }
            }
        });
    }
    private void showError(String message) {
        JLabel label = new JLabel(message);
        label.setFont(rtlFont);
        label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        JOptionPane.showMessageDialog(this, label, TITLE_ERROR,
                                      JOptionPane.ERROR_MESSAGE);
    }
    private static Font resolveRtlFont() {
    	
        return new Font("Arial", Font.PLAIN, 30);
    }

    private static class NoLatinFilter extends DocumentFilter {
        private static String clean(String s) {
            if (s == null) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < s.length(); i++) {
                char ch = s.charAt(i);
                if (Character.UnicodeScript.of(ch) != Character.UnicodeScript.LATIN) {
                    sb.append(ch);
                }
            }
            return sb.toString();
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text,
                                 AttributeSet attr) throws BadLocationException {
            super.insertString(fb, offset, clean(text), attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text,
                            AttributeSet attrs) throws BadLocationException {
            super.replace(fb, offset, length, clean(text), attrs);
        }
    }

}
