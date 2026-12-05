package edu.persianlearningapp.presentation;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

final class UC9PersianTypingEditor extends JPanel implements Scrollable {
    private static final long serialVersionUID = 1L;
    private static final int TEXT_COLUMNS = 32;
    private static final String UNSUPPORTED_INPUT = "صرف فارسی یا اردو عبارت درج کریں۔ ہندسے استعمال نہ کریں۔";
    private static final Pattern ALLOWED_INPUT = Pattern.compile(
            "[[\\p{IsArabic}&&\\p{L}][\\p{InArabic}&&\\p{M}]"
            + "\\u0640\\u200C\\u200D\\s.,!?؟،؛۔:;«»()'’“”\"/٪%–—…-]*",
            Pattern.UNICODE_CHARACTER_CLASS);

    private final int chapterId;
    private final int questionId;
    private final int displayOrder;
    private final UC9PersianTypingUI.Confirmation confirmation;
    private final JLabel error = new JLabel(" ", SwingConstants.RIGHT);
    private final JTextArea prompt;
    private final JTextArea modelAnswer;
    private final DefaultListModel<UC9AcceptedAlternativeDTO> answers = new DefaultListModel<>();
    private final JList<UC9AcceptedAlternativeDTO> alternatives = new JList<>(answers);
    private final JButton addAnswer = new JButton("شامل کریں");
    private final JButton editAnswer = new JButton("ترمیم کریں");
    private final JButton removeAnswer = new JButton("ہٹائیں");
    private final JButton moveUp = new JButton("اوپر");
    private final JButton moveDown = new JButton("نیچے");

    UC9PersianTypingEditor(int chapterId, UC9PersianTypingQuestionDTO original,
            UC9PersianTypingUI.Confirmation confirmation) {
        this.chapterId = chapterId;
        this.confirmation = confirmation;
        questionId = original == null ? 0 : original.getQuestionId();
        displayOrder = original == null ? 0 : original.getDisplayOrder();
        prompt = inputArea(original == null ? "" : original.getPrompt(), error);
        modelAnswer = inputArea(original == null ? "" : original.getModelAnswer(), error);
        if (original != null) {
            for (UC9AcceptedAlternativeDTO alternative : original.getAlternatives()) {
                answers.addElement(alternative);
            }
        }

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JScrollPane promptScroll = new JScrollPane(prompt);
        addField("سوال کا متن", prompt, promptScroll);
        addField("نمونہ جواب", modelAnswer, new JScrollPane(modelAnswer));
        configureAlternatives();
        JScrollPane answerScroll = new JScrollPane(alternatives);
        addField("متبادل جوابات (اختیاری)", alternatives, answerScroll);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        actions.add(addAnswer);
        actions.add(editAnswer);
        actions.add(removeAnswer);
        actions.add(moveUp);
        actions.add(moveDown);
        actions.setAlignmentX(Component.RIGHT_ALIGNMENT);
        add(actions);
        addAnswer.getAccessibleContext().setAccessibleName("متبادل جواب شامل کریں");
        editAnswer.getAccessibleContext().setAccessibleName("منتخب متبادل جواب کی ترمیم کریں");
        removeAnswer.getAccessibleContext().setAccessibleName("منتخب متبادل جواب ہٹائیں");
        moveUp.getAccessibleContext().setAccessibleName("منتخب متبادل جواب اوپر کریں");
        moveDown.getAccessibleContext().setAccessibleName("منتخب متبادل جواب نیچے کریں");
        addAnswer.addActionListener(event -> editAlternative(-1));
        editAnswer.addActionListener(event -> editAlternative(alternatives.getSelectedIndex()));
        removeAnswer.addActionListener(event -> removeAlternative());
        moveUp.addActionListener(event -> moveAlternative(-1));
        moveDown.addActionListener(event -> moveAlternative(1));
        alternatives.addListSelectionListener(event -> updateAlternativeButtons());
        updateAlternativeButtons();
        AppStyle.apply(this);
        answerScroll.setPreferredSize(promptScroll.getPreferredSize());
    }

    interface AsyncSaveHandler {
        void save(UC9PersianTypingQuestionDTO draft, Runnable onSuccess, Consumer<RemoteAccessException> onFailure);
    }

    void openAsync(Component parent, String title, AsyncSaveHandler saveHandler) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JButton save = new JButton("محفوظ کریں");
        JButton cancel = new JButton("منسوخ کریں");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.add(save);
        actions.add(cancel);
        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.add(error, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.SOUTH);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));
        content.add(new JScrollPane(this, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER), BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);

        save.addActionListener(event -> {
            save.setEnabled(false);
            cancel.setEnabled(false);
            saveHandler.save(
                    buildDraft(),
                    () -> {
                        save.setEnabled(true);
                        cancel.setEnabled(true);
                        dialog.dispose();
                    },
                    ex -> {
                        save.setEnabled(true);
                        cancel.setEnabled(true);
                        error.setText(ex.getMessage());
                    });
        });
        cancel.addActionListener(event -> dialog.dispose());
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(save);
        dialog.getRootPane().registerKeyboardAction(event -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        AppStyle.apply(content);
        SwingUtilities.invokeLater(prompt::requestFocusInWindow);
        showPackedDialog(parent, dialog);
    }

    UC9PersianTypingQuestionDTO buildDraft() {
        UC9PersianTypingQuestionDTO draft = new UC9PersianTypingQuestionDTO(
                questionId, chapterId, prompt.getText(), modelAnswer.getText(), displayOrder);
        List<UC9AcceptedAlternativeDTO> ordered = new ArrayList<>();
        for (int index = 0; index < answers.size(); index++) {
            UC9AcceptedAlternativeDTO answer = answers.getElementAt(index);
            ordered.add(new UC9AcceptedAlternativeDTO(answer.getAlternativeId(), questionId,
                    answer.getAnswerText(), index + 1));
        }
        draft.setAlternatives(ordered);
        return draft;
    }

    private void addField(String title, JComponent control, JScrollPane scroll) {
        JLabel label = new JLabel(title, SwingConstants.RIGHT);
        label.setLabelFor(control);
        JPanel heading = new JPanel(new BorderLayout());
        heading.add(label, BorderLayout.LINE_START);
        heading.setAlignmentX(Component.RIGHT_ALIGNMENT);
        scroll.setAlignmentX(Component.RIGHT_ALIGNMENT);
        add(heading);
        add(Box.createVerticalStrut(4));
        add(scroll);
        add(Box.createVerticalStrut(10));
    }

    private void configureAlternatives() {
        alternatives.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        alternatives.setVisibleRowCount(3);
        alternatives.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focused) {
                String text = "";
                if (value instanceof UC9AcceptedAlternativeDTO) {
                    UC9AcceptedAlternativeDTO answer = (UC9AcceptedAlternativeDTO) value;
                    text = (index + 1) + " — " + UC9PersianTypingUI.oneLine(answer.getAnswerText());
                }
                super.getListCellRendererComponent(list, text, index, selected, focused);
                setHorizontalAlignment(SwingConstants.RIGHT);
                return this;
            }
        });
    }

    private void editAlternative(int index) {
        UC9AcceptedAlternativeDTO previous = index < 0 ? null : answers.getElementAt(index);
        JLabel alternativeError = new JLabel(" ", SwingConstants.RIGHT);
        JTextArea field = inputArea(previous == null ? "" : previous.getAnswerText(), alternativeError);
        field.getAccessibleContext().setAccessibleName("متبادل جواب");
        JPanel content = new JPanel(new BorderLayout(0, 6));
        content.add(new JScrollPane(field), BorderLayout.CENTER);
        content.add(alternativeError, BorderLayout.SOUTH);
        String apply = previous == null ? "شامل کریں" : "تبدیل کریں";
        String cancel = "منسوخ کریں";
        JOptionPane pane = new JOptionPane(content, JOptionPane.PLAIN_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new String[] {apply, cancel}, apply);
        SwingUtilities.invokeLater(field::requestFocusInWindow);
        if (!apply.equals(showOptionPane(this, pane, "متبادل جواب"))) {
            return;
        }
        if (previous == null) {
            answers.addElement(new UC9AcceptedAlternativeDTO(0, questionId, field.getText(), answers.size() + 1));
            alternatives.setSelectedIndex(answers.size() - 1);
        } else {
            answers.setElementAt(new UC9AcceptedAlternativeDTO(previous.getAlternativeId(), questionId,
                    field.getText(), index + 1), index);
        }
    }

    private void removeAlternative() {
        int index = alternatives.getSelectedIndex();
        if (index < 0 || !confirmation.confirm(this, "یہ متبادل جواب ہٹائیں؟",
                answers.getElementAt(index).getAnswerText(), 3)) {
            return;
        }
        answers.removeElementAt(index);
        alternatives.setSelectedIndex(Math.min(index, answers.size() - 1));
        updateAlternativeButtons();
    }

    private void moveAlternative(int offset) {
        int index = alternatives.getSelectedIndex();
        int destination = index + offset;
        if (index < 0 || destination < 0 || destination >= answers.size()) {
            return;
        }
        UC9AcceptedAlternativeDTO moved = answers.getElementAt(index);
        answers.setElementAt(answers.getElementAt(destination), index);
        answers.setElementAt(moved, destination);
        alternatives.setSelectedIndex(destination);
    }

    private void updateAlternativeButtons() {
        int index = alternatives.getSelectedIndex();
        editAnswer.setEnabled(index >= 0);
        removeAnswer.setEnabled(index >= 0);
        moveUp.setEnabled(index > 0);
        moveDown.setEnabled(index >= 0 && index + 1 < answers.size());
    }

    static JTextArea answerArea(String text, int rows) {
        JTextArea area = new JTextArea(text, rows, TEXT_COLUMNS);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setCaretPosition(0);
        return area;
    }

    static JTextArea inputArea(String text, JLabel feedback) {
        // Load any saved text first so an older record can be corrected in this editor.
        JTextArea field = answerArea(text, 3);
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass bypass, int offset, String value, AttributeSet attributes)
                    throws BadLocationException {
                replace(bypass, offset, 0, value, attributes);
            }

            @Override
            public void remove(FilterBypass bypass, int offset, int length) throws BadLocationException {
                replace(bypass, offset, length, "", null);
            }

            @Override
            public void replace(FilterBypass bypass, int offset, int length, String value, AttributeSet attributes)
                    throws BadLocationException {
                if (value != null && !isAllowedInput(value)) {
                    feedback.setText(UNSUPPORTED_INPUT);
                    return;
                }
                super.replace(bypass, offset, length, value, attributes);
                if (UNSUPPORTED_INPUT.equals(feedback.getText())) {
                    feedback.setText(" ");
                }
            }
        });
        return field;
    }

    private static boolean isAllowedInput(String text) {
        return text != null && ALLOWED_INPUT.matcher(text).matches();
    }

    static Object showOptionPane(Component parent, JOptionPane pane, String title) {
        JDialog dialog = pane.createDialog(parent, title);
        AppStyle.apply(pane);
        showPackedDialog(parent, dialog);
        dialog.dispose();
        return pane.getValue();
    }

    private static void showPackedDialog(Component parent, JDialog dialog) {
        dialog.setResizable(true);
        dialog.pack();
        Rectangle screen = dialog.getGraphicsConfiguration().getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(dialog.getGraphicsConfiguration());
        int width = screen.width - insets.left - insets.right;
        int height = screen.height - insets.top - insets.bottom;
        Window owner = SwingUtilities.getWindowAncestor(parent);
        if (owner != null && owner.isShowing()) {
            width = Math.min(width, owner.getWidth());
            height = Math.min(height, owner.getHeight());
        }
        dialog.setSize(Math.min(dialog.getWidth(), width), Math.min(dialog.getHeight(), height));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return Math.max(16, visible.height - 16);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
