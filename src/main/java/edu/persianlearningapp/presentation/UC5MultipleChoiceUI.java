package edu.persianlearningapp.presentation;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridLayout;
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
import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.dao.DataAccessException;
public class UC5MultipleChoiceUI extends JPanel {
private static final long serialVersionUID = 1L;
private final IBusinessFacade businessFacade;
private final JComboBox<ChapterDTO> chapterBox = new JComboBox<ChapterDTO>();
private final JTextArea promptArea = new JTextArea(4, 30);
private final JPanel optionsPanel = new JPanel(new GridLayout(0, 1, 10, 10));
private final ButtonGroup correctAnswerGroup = new ButtonGroup();
private final DefaultListModel<UC5MultipleChoiceQuestionDTO> questionListModel = new DefaultListModel<UC5MultipleChoiceQuestionDTO>();
private final JList<UC5MultipleChoiceQuestionDTO> questionList = new JList<UC5MultipleChoiceQuestionDTO>(questionListModel);
private boolean loadingChapters;
public UC5MultipleChoiceUI(IBusinessFacade businessFacade) {
this.businessFacade = businessFacade;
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
JButton saveButton = new JButton("محفوظ کریں");
JPanel savePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
savePanel.add(saveButton);
add(savePanel, BorderLayout.SOUTH);
saveButton.addActionListener(event -> saveQuestion());
chapterBox.setRenderer(new DefaultListCellRenderer() {
private static final long serialVersionUID = 1L;
@Override
public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focused) {
JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
if (value instanceof ChapterDTO) {
ChapterDTO chapter = (ChapterDTO) value;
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
JButton deleteButton = new JButton("سوال حذف کریں");
JPanel questionButtons = new JPanel(new FlowLayout(FlowLayout.CENTER));
questionButtons.add(viewButton);
questionButtons.add(deleteButton);
savedQuestionsPanel.add(questionButtons, BorderLayout.SOUTH);
viewButton.addActionListener(event -> viewQuestion());
deleteButton.addActionListener(event -> deleteQuestion());
topPanel.add(savedQuestionsPanel, BorderLayout.SOUTH);
chapterBox.addActionListener(event -> {
if (!loadingChapters) {
loadQuestions();
}
});
loadChapters();
}
private void addOptionRow() {
if (optionsPanel.getComponentCount() >= Short.MAX_VALUE) {
JOptionPane.showMessageDialog(this, "اختیارات کی تعداد مقررہ حد تک پہنچ گئی ہے۔", "اطلاع", JOptionPane.INFORMATION_MESSAGE);
return;
}
JPanel row = new JPanel(new BorderLayout(10, 0));
JTextField optionText = new JTextField(25);
JRadioButton correctButton = new JRadioButton("درست جواب");
JButton removeButton = new JButton("ہٹائیں");
correctAnswerGroup.add(correctButton);
row.add(optionText, BorderLayout.CENTER);
row.add(correctButton, BorderLayout.EAST);
row.add(removeButton, BorderLayout.WEST);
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
private void saveQuestion() {
ChapterDTO chapter = (ChapterDTO) chapterBox.getSelectedItem();
if (chapter == null) {
JOptionPane.showMessageDialog(this, "پہلے ایک باب منتخب کریں۔", "خرابی", JOptionPane.ERROR_MESSAGE);
return;
}
UC5MultipleChoiceQuestionDTO question = new UC5MultipleChoiceQuestionDTO.Builder().chapterId(chapter.getId()).prompt(promptArea.getText()).displayOrder(0).build();
for (int index = 0; index < optionsPanel.getComponentCount(); index++) {
JPanel row = (JPanel) optionsPanel.getComponent(index);
BorderLayout layout = (BorderLayout) row.getLayout();
JTextField optionText = (JTextField) layout.getLayoutComponent(BorderLayout.CENTER);
JRadioButton correctButton = (JRadioButton) layout.getLayoutComponent(BorderLayout.EAST);
short optionOrder = (short) (index + 1);
UC5AnswerOptionDTO option = new UC5AnswerOptionDTO((short) 0, optionText.getText(), optionOrder, correctButton.isSelected());
question.addOption(option);
}
try {
businessFacade.createMCQ(question);
} catch (BusinessException e) {
JOptionPane.showMessageDialog(this, e.getMessage(), "خرابی", JOptionPane.ERROR_MESSAGE);
return;
} catch (DataAccessException e) {
JOptionPane.showMessageDialog(this, "سوال محفوظ نہیں ہو سکا۔ ڈیٹا بیس کا کنکشن چیک کریں۔", "خرابی", JOptionPane.ERROR_MESSAGE);
return;
}
clearQuestionForm();
JOptionPane.showMessageDialog(this, "سوال محفوظ ہو گیا۔ آپ اگلا سوال درج کر سکتے ہیں۔", "محفوظ", JOptionPane.INFORMATION_MESSAGE);
loadQuestions();
}
private void viewQuestion() {
ChapterDTO chapter = (ChapterDTO) chapterBox.getSelectedItem();
UC5MultipleChoiceQuestionDTO selected = questionList.getSelectedValue();
if (chapter == null || selected == null) {
JOptionPane.showMessageDialog(this, "فہرست سے ایک سوال منتخب کریں۔", "اطلاع", JOptionPane.INFORMATION_MESSAGE);
return;
}
try {
UC5MultipleChoiceQuestionDTO question = businessFacade.getMCQ(chapter.getId(), selected.getQuestionId());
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
} catch (BusinessException e) {
JOptionPane.showMessageDialog(this, e.getMessage(), "خرابی", JOptionPane.ERROR_MESSAGE);
} catch (DataAccessException e) {
JOptionPane.showMessageDialog(this, "سوال کی تفصیل لوڈ نہیں ہو سکی۔", "خرابی", JOptionPane.ERROR_MESSAGE);
}
}
private void deleteQuestion() {
ChapterDTO chapter = (ChapterDTO) chapterBox.getSelectedItem();
UC5MultipleChoiceQuestionDTO selected = questionList.getSelectedValue();
if (chapter == null || selected == null) {
JOptionPane.showMessageDialog(this, "فہرست سے ایک سوال منتخب کریں۔", "اطلاع", JOptionPane.INFORMATION_MESSAGE);
return;
}
int choice = JOptionPane.showConfirmDialog(this, "کیا آپ منتخب سوال اور اس کے تمام اختیارات حذف کرنا چاہتے ہیں؟", "حذف کی تصدیق", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
if (choice != JOptionPane.YES_OPTION) {
return;
}
try {
businessFacade.deleteMCQ(chapter.getId(), selected.getQuestionId(), true);
} catch (BusinessException e) {
JOptionPane.showMessageDialog(this, e.getMessage(), "خرابی", JOptionPane.ERROR_MESSAGE);
return;
} catch (DataAccessException e) {
JOptionPane.showMessageDialog(this, "سوال حذف نہیں ہو سکا۔ ڈیٹا بیس کا کنکشن چیک کریں۔", "خرابی", JOptionPane.ERROR_MESSAGE);
return;
}
JOptionPane.showMessageDialog(this, "سوال حذف ہو گیا۔", "حذف", JOptionPane.INFORMATION_MESSAGE);
loadQuestions();
}
private void clearQuestionForm() {
promptArea.setText("");
correctAnswerGroup.clearSelection();
for (Component component : optionsPanel.getComponents()) {
JPanel row = (JPanel) component;
BorderLayout layout = (BorderLayout) row.getLayout();
JRadioButton correctButton = (JRadioButton) layout.getLayoutComponent(BorderLayout.EAST);
correctAnswerGroup.remove(correctButton);
}
optionsPanel.removeAll();
addOptionRow();
addOptionRow();
promptArea.requestFocusInWindow();
}
private void loadQuestions() {
questionListModel.clear();
ChapterDTO chapter = (ChapterDTO) chapterBox.getSelectedItem();
if (chapter == null) {
return;
}
try {
List<UC5MultipleChoiceQuestionDTO> questions = businessFacade.listMCQs(chapter.getId());
for (UC5MultipleChoiceQuestionDTO question : questions) {
questionListModel.addElement(question);
}
} catch (BusinessException e) {
JOptionPane.showMessageDialog(this, e.getMessage(), "خرابی", JOptionPane.ERROR_MESSAGE);
} catch (DataAccessException e) {
JOptionPane.showMessageDialog(this, "سوالات کی فہرست لوڈ نہیں ہو سکی۔", "خرابی", JOptionPane.ERROR_MESSAGE);
}
}
private void loadChapters() {
try {
List<ChapterDTO> chapters = businessFacade.listChapters();
loadingChapters = true;
try {
chapterBox.removeAllItems();
for (ChapterDTO chapter : chapters) {
chapterBox.addItem(chapter);
}
} finally {
loadingChapters = false;
}
chapterBox.setEnabled(!chapters.isEmpty());
loadQuestions();
} catch (DataAccessException e) {
chapterBox.setEnabled(false);
JOptionPane.showMessageDialog(this, "ابواب لوڈ نہیں ہو سکے۔ ڈیٹا بیس کا کنکشن چیک کریں۔", "خرابی", JOptionPane.ERROR_MESSAGE);
}
}
}