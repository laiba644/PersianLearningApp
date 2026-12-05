package edu.persianlearningapp.presentation;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;
public class UC5MultipleChoiceUI extends JPanel implements Observer {
private static final long serialVersionUID = 1L;
private final IClientBusinessFacade businessFacade;
private final LearningEventSource events;
private final JComboBox<UC1ChapterDTO> chapterBox = new JComboBox<UC1ChapterDTO>();
private final JTextArea promptArea = new JTextArea(4, 30);
private final JPanel optionsPanel = new JPanel(new GridLayout(0, 1, 10, 10));
private final ButtonGroup correctAnswerGroup = new ButtonGroup();
private final DefaultListModel<UC5MultipleChoiceQuestionDTO> questionListModel = new DefaultListModel<UC5MultipleChoiceQuestionDTO>();
private final JList<UC5MultipleChoiceQuestionDTO> questionList = new JList<UC5MultipleChoiceQuestionDTO>(questionListModel);
private final JButton saveButton = new JButton("محفوظ کریں");
private UC5MultipleChoiceQuestionDTO editingQuestion;
private boolean loadingChapters;
private boolean observing;
public UC5MultipleChoiceUI(IClientBusinessFacade businessFacade, LearningEventSource events) {
this.businessFacade = businessFacade;
this.events = events;
setLayout(new BorderLayout(10, 10));
setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
JPanel topPanel = new JPanel(new BorderLayout(10, 15));
JLabel heading = new JLabel("کثیر الانتخابی سوالات", JLabel.CENTER);
AppStyle.heading(heading);
topPanel.add(heading, BorderLayout.NORTH);
JPanel chapterPanel = new JPanel(new BorderLayout(10, 0));
chapterPanel.add(new JLabel("باب منتخب کریں:"), BorderLayout.EAST);
chapterPanel.add(chapterBox, BorderLayout.CENTER);
topPanel.add(chapterPanel, BorderLayout.CENTER);
add(topPanel, BorderLayout.NORTH);
JPanel questionPanel = new JPanel(new BorderLayout(10, 10));
questionPanel.add(new JLabel("سوال کا متن:"), BorderLayout.NORTH);
promptArea.setLineWrap(true);
restrictUrduPersianInput(promptArea);
promptArea.setWrapStyleWord(true);
questionPanel.add(new JScrollPane(promptArea), BorderLayout.CENTER);
JPanel formPanel = new JPanel(new BorderLayout(10, 10));
formPanel.add(questionPanel, BorderLayout.NORTH);
JPanel answersPanel = new JPanel(new BorderLayout(10, 10));
answersPanel.add(new JLabel("اختیارات درج کریں اور درست جواب منتخب کریں:"), BorderLayout.NORTH);
JPanel optionsContainer = new JPanel(new BorderLayout());
optionsContainer.add(optionsPanel, BorderLayout.NORTH);
JScrollPane optionsScrollPane = new JScrollPane(optionsContainer);
optionsScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
answersPanel.add(optionsScrollPane, BorderLayout.CENTER);
JButton addOptionButton = new JButton("اختیار شامل کریں");
JPanel optionButtons = new JPanel(new FlowLayout(FlowLayout.CENTER));
optionButtons.add(addOptionButton);
answersPanel.add(optionButtons, BorderLayout.SOUTH);
addOptionButton.addActionListener(event -> addOptionRow());
formPanel.add(answersPanel, BorderLayout.CENTER);
addOptionRow();
addOptionRow();
add(formPanel, BorderLayout.CENTER);
JButton newButton = new JButton("نیا سوال");
JPanel savePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
savePanel.add(saveButton);
savePanel.add(newButton);
add(savePanel, BorderLayout.SOUTH);
saveButton.addActionListener(event -> saveQuestion());
newButton.addActionListener(event -> newQuestion());
chapterBox.setRenderer(new DefaultListCellRenderer() {
private static final long serialVersionUID = 1L;
@Override
public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
if (value instanceof UC1ChapterDTO) {
UC1ChapterDTO chapter = (UC1ChapterDTO) value;
label.setText(chapter.getId() + " | " + chapter.getTitle());
}
label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
return label;
}
});
questionList.setVisibleRowCount(3);
questionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
questionList.setCellRenderer(new DefaultListCellRenderer() {
private static final long serialVersionUID = 1L;
@Override
public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
if (value instanceof UC5MultipleChoiceQuestionDTO) {
UC5MultipleChoiceQuestionDTO question = (UC5MultipleChoiceQuestionDTO) value;
label.setText(question.getDisplayOrder() + " | " + question.getPrompt());
}
label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
return label;
}
});
JPanel savedQuestionsPanel = new JPanel(new BorderLayout(10, 5));
savedQuestionsPanel.add(new JLabel("محفوظ سوالات:"), BorderLayout.NORTH);
savedQuestionsPanel.add(new JScrollPane(questionList), BorderLayout.CENTER);
JButton viewButton = new JButton("سوال دیکھیں");
JButton editButton = new JButton("ترمیم کریں");
JButton deleteButton = new JButton("سوال حذف کریں");
JPanel questionButtons = new JPanel(new FlowLayout(FlowLayout.CENTER));
questionButtons.add(viewButton);
questionButtons.add(editButton);
questionButtons.add(deleteButton);
savedQuestionsPanel.add(questionButtons, BorderLayout.SOUTH);
viewButton.addActionListener(event -> viewQuestion());
editButton.addActionListener(event -> editQuestion());
deleteButton.addActionListener(event -> deleteQuestion());
topPanel.add(savedQuestionsPanel, BorderLayout.SOUTH);
chapterBox.addActionListener(event -> {
if (!loadingChapters) {
updateFormControls();
loadQuestions();
}
});
saveButton.setEnabled(false);
}
@Override
public void addNotify() {
super.addNotify();
if (!observing) {
events.addObserver(this);
observing = true;
SwingUtilities.invokeLater(() -> {
if (observing) {
loadChapters();
}
});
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
SwingUtilities.invokeLater(() -> {
if (observing) {
loadChapters();
}
});
}
private void updateFormControls() {
UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();
chapterBox.setEnabled(editingQuestion == null && chapterBox.getItemCount() > 0);
boolean canSave = chapter != null;
if (editingQuestion != null) {
canSave = canSave && chapter.getId() == editingQuestion.getChapterId();
}
saveButton.setEnabled(canSave);
}
private void addOptionRow() {
addOptionRow((short) 0, "", false);
}
private void addOptionRow(short optionId, String text, boolean correct) {
if (optionsPanel.getComponentCount() >= Short.MAX_VALUE) {
JOptionPane.showMessageDialog(this, "اختیارات کی تعداد مقررہ حد تک پہنچ گئی ہے۔", "اطلاع", JOptionPane.INFORMATION_MESSAGE);
return;
}
JPanel row = new JPanel(new BorderLayout(10, 0));
row.putClientProperty("optionId", optionId);
JTextField optionText = new JTextField(text, 25);
restrictUrduPersianInput(optionText);
JRadioButton correctButton = new JRadioButton("درست جواب");
JButton removeButton = new JButton("ہٹائیں");
JButton upButton = new JButton("اوپر");
JButton downButton = new JButton("نیچے");
JPanel rowButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
rowButtons.add(upButton);
rowButtons.add(downButton);
rowButtons.add(removeButton);
correctAnswerGroup.add(correctButton);
correctButton.setSelected(correct);
row.add(optionText, BorderLayout.CENTER);
row.add(correctButton, BorderLayout.EAST);
row.add(rowButtons, BorderLayout.WEST);
upButton.addActionListener(event -> moveOption(row, -1));
downButton.addActionListener(event -> moveOption(row, 1));
removeButton.addActionListener(event -> {
if (optionsPanel.getComponentCount() <= 2) {
JOptionPane.showMessageDialog(this, "کم از کم دو اختیارات ضروری ہیں۔", "اطلاع", JOptionPane.INFORMATION_MESSAGE);
return;
}
int choice = JOptionPane.showConfirmDialog(this, "کیا آپ یہ اختیار ہٹانا چاہتے ہیں؟", "تصدیق", JOptionPane.YES_NO_OPTION);
if (choice != JOptionPane.YES_OPTION) {
return;
}
if (correctButton.isSelected()) {
correctAnswerGroup.clearSelection();
}
correctAnswerGroup.remove(correctButton);
optionsPanel.remove(row);
optionsPanel.revalidate();
optionsPanel.repaint();
});
optionsPanel.add(row);
AppStyle.apply(row);
optionsPanel.revalidate();
optionsPanel.repaint();
}
private void moveOption(JPanel row, int direction) {
int currentIndex = optionsPanel.getComponentZOrder(row);
if (currentIndex < 0) {
return;
}
int newIndex = currentIndex + direction;
if (newIndex < 0 || newIndex >= optionsPanel.getComponentCount()) {
return;
}
optionsPanel.setComponentZOrder(row, newIndex);
optionsPanel.revalidate();
optionsPanel.repaint();
}
private void saveQuestion() {
UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();
if (chapter == null) {
showError("پہلے ایک موجودہ باب منتخب کریں۔");
return;
}
int questionId = 0;
int displayOrder = 0;
int chapterId = chapter.getId();
if (editingQuestion != null) {
if (chapterId != editingQuestion.getChapterId()) {
showError("ترمیم والے سوال کا باب منتخب نہیں ہے۔");
return;
}
questionId = editingQuestion.getQuestionId();
displayOrder = editingQuestion.getDisplayOrder();
}
UC5MultipleChoiceQuestionDTO question = new UC5MultipleChoiceQuestionDTO.Builder().questionId(questionId).chapterId(chapterId).prompt(promptArea.getText()).displayOrder(displayOrder).build();
for (int index = 0; index < optionsPanel.getComponentCount(); index++) {
JPanel row = (JPanel) optionsPanel.getComponent(index);
BorderLayout layout = (BorderLayout) row.getLayout();
JTextField optionText = (JTextField) layout.getLayoutComponent(BorderLayout.CENTER);
JRadioButton correctButton = (JRadioButton) layout.getLayoutComponent(BorderLayout.EAST);
short optionId = (Short) row.getClientProperty("optionId");
short optionOrder = (short) (index + 1);
UC5AnswerOptionDTO option = new UC5AnswerOptionDTO(optionId, optionText.getText(), optionOrder, correctButton.isSelected());
question.addOption(option);
}
final boolean isNew = editingQuestion == null;
RemoteTask.run(
        this,
        Arrays.asList(chapterBox, questionList, saveButton),
        () -> {
            if (isNew) {
                businessFacade.createMCQ(question);
            } else {
                businessFacade.updateMCQ(question);
            }
            return null;
        },
        ignored -> {
            clearQuestionForm();
            loadQuestions();
            JOptionPane.showMessageDialog(this, "سوال محفوظ ہو گیا۔", "محفوظ", JOptionPane.INFORMATION_MESSAGE);
        },
        e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadQuestions));
}
private void editQuestion() {
UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();
UC5MultipleChoiceQuestionDTO selected = questionList.getSelectedValue();
if (chapter == null || selected == null) {
showError("فہرست سے ایک سوال منتخب کریں۔");
return;
}
if (!confirmReplaceForm()) {
return;
}
final int chapterId = chapter.getId();
final int questionId = selected.getQuestionId();
RemoteTask.run(
        this,
        Arrays.asList(chapterBox, questionList, saveButton),
        () -> businessFacade.getMCQ(chapterId, questionId),
        question -> {
            removeAllOptionRows();
            editingQuestion = question;
            promptArea.setText(question.getPrompt());
            for (UC5AnswerOptionDTO option : question.getOptions()) {
                addOptionRow(option.getOptionId(), option.getOptionText(), option.isCorrect());
            }
            saveButton.setText("تبدیلیاں محفوظ کریں");
            updateFormControls();
            promptArea.setCaretPosition(0);
            promptArea.requestFocusInWindow();
        },
        e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadQuestions));
}
private void newQuestion() {
if (!confirmReplaceForm()) {
return;
}
clearQuestionForm();
questionList.clearSelection();
}
private boolean confirmReplaceForm() {
if (!hasFormContent()) {
return true;
}
int choice = JOptionPane.showConfirmDialog(this, "موجودہ فارم بدل جائے گا۔ غیر محفوظ تبدیلیاں ضائع ہو جائیں گی۔ کیا آپ جاری رکھنا چاہتے ہیں؟", "تصدیق", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
return choice == JOptionPane.YES_OPTION;
}
private boolean hasFormContent() {
if (editingQuestion != null || !promptArea.getText().isEmpty()) {
return true;
}
if (correctAnswerGroup.getSelection() != null || optionsPanel.getComponentCount() != 2) {
return true;
}
for (Component component : optionsPanel.getComponents()) {
JPanel row = (JPanel) component;
BorderLayout layout = (BorderLayout) row.getLayout();
JTextField optionText = (JTextField) layout.getLayoutComponent(BorderLayout.CENTER);
if (!optionText.getText().isEmpty()) {
return true;
}
}
return false;
}
private void viewQuestion() {
UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();
UC5MultipleChoiceQuestionDTO selected = questionList.getSelectedValue();
if (chapter == null || selected == null) {
showError("فہرست سے ایک سوال منتخب کریں۔");
return;
}
final int chapterId = chapter.getId();
final int questionId = selected.getQuestionId();
RemoteTask.run(
        this,
        Arrays.asList(chapterBox, questionList, saveButton),
        () -> businessFacade.getMCQ(chapterId, questionId),
        question -> {
            StringBuilder details = new StringBuilder();
            details.append("سوال: ").append(question.getPrompt()).append("\n\n");
            for (UC5AnswerOptionDTO option : question.getOptions()) {
                details.append(option.getDisplayOrder()).append("۔ ").append(option.getOptionText());
                if (option.isCorrect()) {
                    details.append("  (درست جواب)");
                }
                details.append("\n");
            }
            JTextArea detailsArea = new JTextArea(10, 35);
            detailsArea.setText(details.toString());
            detailsArea.setEditable(false);
            detailsArea.setLineWrap(true);
            detailsArea.setWrapStyleWord(true);
            detailsArea.setCaretPosition(0);
            JScrollPane detailsScrollPane = new JScrollPane(detailsArea);
            AppStyle.apply(detailsScrollPane);
            JOptionPane.showMessageDialog(this, detailsScrollPane, "سوال کی تفصیل", JOptionPane.PLAIN_MESSAGE);
        },
        e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadQuestions));
}
private void deleteQuestion() {
UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();
UC5MultipleChoiceQuestionDTO selected = questionList.getSelectedValue();
if (chapter == null || selected == null) {
showError("فہرست سے ایک سوال منتخب کریں۔");
return;
}
int choice = JOptionPane.showConfirmDialog(this, "کیا آپ منتخب سوال اور اس کے تمام اختیارات حذف کرنا چاہتے ہیں؟", "حذف کی تصدیق", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
if (choice != JOptionPane.YES_OPTION) {
return;
}
final int chapterId = chapter.getId();
final int questionId = selected.getQuestionId();
RemoteTask.run(
        this,
        Arrays.asList(chapterBox, questionList, saveButton),
        () -> {
            businessFacade.deleteMCQ(chapterId, questionId, true);
            return null;
        },
        ignored -> {
            if (editingQuestion != null && editingQuestion.getQuestionId() == questionId) {
                clearQuestionForm();
            }
            JOptionPane.showMessageDialog(this, "سوال حذف ہو گیا۔", "حذف", JOptionPane.INFORMATION_MESSAGE);
            loadQuestions();
        },
        e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadQuestions));
}
private void removeAllOptionRows() {
correctAnswerGroup.clearSelection();
for (Component component : optionsPanel.getComponents()) {
JPanel row = (JPanel) component;
BorderLayout layout = (BorderLayout) row.getLayout();
JRadioButton correctButton = (JRadioButton) layout.getLayoutComponent(BorderLayout.EAST);
correctAnswerGroup.remove(correctButton);
}
optionsPanel.removeAll();
optionsPanel.revalidate();
optionsPanel.repaint();
}
private void clearQuestionForm() {
editingQuestion = null;
promptArea.setText("");
removeAllOptionRows();
addOptionRow();
addOptionRow();
saveButton.setText("محفوظ کریں");
updateFormControls();
promptArea.requestFocusInWindow();
}
private void loadQuestions() {
final UC5MultipleChoiceQuestionDTO previous = questionList.getSelectedValue();
questionListModel.clear();
UC1ChapterDTO chapter = (UC1ChapterDTO) chapterBox.getSelectedItem();
if (chapter == null) {
return;
}
final int chapterId = chapter.getId();
RemoteTask.run(
        this,
        Arrays.asList(chapterBox, questionList, saveButton),
        () -> businessFacade.listMCQs(chapterId),
        questions -> {
            for (UC5MultipleChoiceQuestionDTO question : questions) {
                questionListModel.addElement(question);
                if (previous != null && previous.getQuestionId() == question.getQuestionId()) {
                    questionList.setSelectedValue(question, true);
                }
            }
        },
        e -> RemoteFailurePresenter.handle(this, e, businessFacade, this::loadQuestions));
}
private void loadChapters() {
final UC1ChapterDTO previous = (UC1ChapterDTO) chapterBox.getSelectedItem();
int previousIdTmp = previous == null ? 0 : previous.getId();
if (editingQuestion != null) {
previousIdTmp = editingQuestion.getChapterId();
}
final int previousId = previousIdTmp;
RemoteTask.run(
        this,
        Arrays.asList(chapterBox, questionList, saveButton),
        () -> businessFacade.listChapters(),
        chapters -> {
            boolean foundPrevious = false;
            loadingChapters = true;
            try {
                chapterBox.removeAllItems();
                for (UC1ChapterDTO chapter : chapters) {
                    chapterBox.addItem(chapter);
                }
                if (previousId > 0) {
                    chapterBox.setSelectedItem(null);
                    for (UC1ChapterDTO chapter : chapters) {
                        if (chapter.getId() == previousId) {
                            chapterBox.setSelectedItem(chapter);
                            foundPrevious = true;
                            break;
                        }
                    }
                } else if (hasFormContent()) {
                    chapterBox.setSelectedItem(null);
                }
            } finally {
                loadingChapters = false;
            }
            updateFormControls();
            loadQuestions();
            if (previous != null && !foundPrevious) {
                JOptionPane.showMessageDialog(this, "منتخب باب اب موجود نہیں ہے۔ فارم کا متن برقرار ہے۔", "اطلاع", JOptionPane.INFORMATION_MESSAGE);
            }
        },
        e -> {
            saveButton.setEnabled(false);
            RemoteFailurePresenter.handle(this, e, businessFacade, this::loadChapters);
        });
}
private void showError(String message) {
JOptionPane.showMessageDialog(this, message, "خرابی", JOptionPane.ERROR_MESSAGE);
}
private static void restrictUrduPersianInput(JTextComponent field) {
    AbstractDocument document = (AbstractDocument) field.getDocument();

    document.setDocumentFilter(new DocumentFilter() {
        @Override
        public void insertString(FilterBypass fb, int offset, String text,AttributeSet attributes) throws BadLocationException {
            replace(fb, offset, 0, text, attributes);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length,String text, AttributeSet attributes) throws BadLocationException {
            if (text == null|| text.codePoints().allMatch(UC5MultipleChoiceUI::isAllowedInput)) {
                fb.replace(offset, length, text, attributes);
            }
        }
    });
}

private static boolean isAllowedInput(int ch) {
    if (ch == ' ' || ch == '\n' || ch == '\r'|| ch == '\u200C' || ch == '\u200D') {
        return true;
    }

    if ((ch >= '0' && ch <= '9')|| (ch >= '\u0660' && ch <= '\u0669')|| (ch >= '\u06F0' && ch <= '\u06F9')) {
        return true;
    }

    if (".,!?;:()[]«»\"'،۔؟؛٪-–/".indexOf(ch) >= 0) {
        return true;
    }

    return (Character.isLetter(ch)&& Character.UnicodeScript.of(ch) == Character.UnicodeScript.ARABIC)|| (ch >= '\u064B' && ch <= '\u065F');
}
}