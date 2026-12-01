package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.business.BusinessFacade;
import edu.persianlearningapp.business.StubDALFacade;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

class UC9PersianTypingUITest {
    private static final int CHAPTER = 1;
    private static final int FIRST = 21;
    private static final int SECOND = 22;

    @Test
    void promptAndModelFieldsBlockTypingAndPastingUnsupportedText() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            UC9PersianTypingEditor editor = new UC9PersianTypingEditor(CHAPTER, null, new ConfirmationStub());
            List<JTextArea> fields = components(editor, JTextArea.class);
            assertEquals(2, fields.size());
            for (JTextArea field : fields) {
                assertFalse(field.getComponentOrientation().isLeftToRight());
                assertEquals(3, field.getRows());
                assertEquals(32, field.getColumns());
                field.append("English");
                assertEquals("", field.getText());
                field.replaceSelection("کتاب book");
                assertEquals("", field.getText());
                field.replaceSelection("کتابِ دوازده، شمارہ سوم۔");
                field.append(" Cyrillic Ж");
                field.append("123");
                field.append("۱۲۳");
                field.append("١٢٣");
                assertEquals("کتابِ دوازده، شمارہ سوم۔", field.getText());
                field.selectAll();
                field.replaceSelection("کتاب ۳");
                assertEquals("کتابِ دوازده، شمارہ سوم۔", field.getText());
                field.selectAll();
                field.replaceSelection("یہ کتاب ہے۔");
                assertEquals("یہ کتاب ہے۔", field.getText());
            }
        });
    }

    @Test
    void alternativeInputRejectsInvalidReplacementAndAllowsCorrectingSavedText() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JLabel feedback = new JLabel(" ");
            JTextArea field = UC9PersianTypingEditor.inputArea("Previously saved English", feedback);
            assertEquals("Previously saved English", field.getText());
            field.selectAll();
            field.replaceSelection("دفتر notebook");
            assertEquals("Previously saved English", field.getText());
            assertTrue(feedback.getText().contains("صرف فارسی یا اردو"));
            field.selectAll();
            field.replaceSelection("دفترِ من — ۱۲");
            assertEquals("Previously saved English", field.getText());
            field.selectAll();
            field.replaceSelection("دفترِ من — دوازده");
            assertEquals("دفترِ من — دوازده", field.getText());
            assertEquals(" ", feedback.getText());
        });
    }

    @Test
    void refusesStaleOrderThenSwapsOnlyThePersianTypingSlots() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LearningEventSource events = new LearningEventSource();
            FacadeStub facade = new FacadeStub(events);
            UC9PersianTypingUI panel = new UC9PersianTypingUI(facade, events, new ConfirmationStub());
            panel.refreshChapters();
            JTable table = components(panel, JTable.class).get(0);
            assertEquals(1, table.getValueAt(0, 0));
            assertEquals(2, table.getValueAt(1, 0));
            table.setRowSelectionInterval(0, 0);
            assertFalse(button(panel, "اوپر").isEnabled());
            assertTrue(button(panel, "نیچے").isEnabled());

            facade.order = new ArrayList<>(Arrays.asList(12, FIRST, 11, SECOND, 10));
            button(panel, "نیچے").doClick(0);
            assertEquals(0, facade.orderWrites);
            assertTrue(components(panel, JLabel.class).stream()
                    .anyMatch(label -> String.valueOf(label.getText()).contains("ترتیب بدل گئی ہے")));

            button(panel, "نیچے").doClick(0);
            assertEquals(Arrays.asList(12, SECOND, 11, FIRST, 10), facade.order);
            assertEquals(1, facade.orderWrites);
            assertEquals(1, table.getSelectedRow());
        });
    }

    @Test
    void questionDeletionPreviewsTheAnswersAndRespectsConfirmation() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LearningEventSource events = new LearningEventSource();
            FacadeStub facade = new FacadeStub(events);
            ConfirmationStub confirmation = new ConfirmationStub();
            UC9PersianTypingUI panel = new UC9PersianTypingUI(facade, events, confirmation);
            panel.refreshChapters();
            JTable table = components(panel, JTable.class).get(0);
            table.setRowSelectionInterval(0, 0);

            button(panel, "سوال حذف کریں").doClick(0);
            assertEquals(8, confirmation.rows);
            assertTrue(confirmation.preview.contains("نام چیست؟"));
            assertTrue(confirmation.preview.contains("کتاب"));
            assertTrue(confirmation.preview.contains("دفتر"));
            assertEquals(Collections.singletonList(false), facade.deleteDecisions);
            assertEquals(2, table.getRowCount());

            confirmation.accept = true;
            button(panel, "سوال حذف کریں").doClick(0);
            assertEquals(Arrays.asList(false, true), facade.deleteDecisions);
            assertEquals(1, table.getRowCount());
            assertFalse(facade.questions.containsKey(FIRST));
            assertEquals(1, table.getValueAt(0, 0));
            assertEquals(Arrays.asList(10, 11, SECOND, 12), facade.order);
        });
    }

    @Test
    void alternativeReorderKeepsIdsAndDeletionOnlyChangesTheConfirmedDraft() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ConfirmationStub confirmation = new ConfirmationStub();
            UC9PersianTypingQuestionDTO original = question(FIRST, 2);
            UC9PersianTypingEditor editor = new UC9PersianTypingEditor(CHAPTER, original, confirmation);
            JList<?> alternatives = components(editor, JList.class).get(0);
            alternatives.setSelectedIndex(0);
            button(editor, "نیچے").doClick(0);
            List<UC9AcceptedAlternativeDTO> ordered = editor.buildDraft().getAlternatives();
            assertEquals(42, ordered.get(0).getAlternativeId());
            assertEquals(41, ordered.get(1).getAlternativeId());
            assertEquals(1, ordered.get(0).getDisplayOrder());

            button(editor, "ہٹائیں").doClick(0);
            assertEquals("دفتر", confirmation.preview);
            assertEquals(3, confirmation.rows);
            assertEquals(2, editor.buildDraft().getAlternatives().size());
            confirmation.accept = true;
            button(editor, "ہٹائیں").doClick(0);
            assertEquals(1, editor.buildDraft().getAlternatives().size());
            assertEquals(2, original.getAlternatives().size());
            assertEquals(41, original.getAlternatives().get(0).getAlternativeId());
        });
    }

    private static UC9PersianTypingQuestionDTO question(int id, int position) {
        UC9PersianTypingQuestionDTO question = new UC9PersianTypingQuestionDTO(
                id, CHAPTER, "نام چیست؟", "کتاب", position);
        question.setAlternatives(Arrays.asList(
                new UC9AcceptedAlternativeDTO(41, id, "دفتر", 1),
                new UC9AcceptedAlternativeDTO(42, id, "جزوه", 2)));
        return question;
    }

    private static JButton button(Component root, String text) {
        return components(root, JButton.class).stream()
                .filter(button -> text.equals(button.getText()))
                .findFirst().orElseThrow(() -> new AssertionError(text));
    }

    private static <T extends Component> List<T> components(Component root, Class<T> type) {
        List<T> matches = new ArrayList<>();
        if (type.isInstance(root)) {
            matches.add(type.cast(root));
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                matches.addAll(components(child, type));
            }
        }
        return matches;
    }

    private static final class ConfirmationStub implements UC9PersianTypingUI.Confirmation {
        private boolean accept;
        private int rows;
        private String preview;

        @Override
        public boolean confirm(Component parent, String title, String text, int rows) {
            this.rows = rows;
            preview = text;
            return accept;
        }
    }

    private static final class FacadeStub extends BusinessFacade {
        private final Map<Integer, UC9PersianTypingQuestionDTO> questions = new HashMap<>();
        private List<Integer> order = new ArrayList<>(Arrays.asList(10, FIRST, 11, SECOND, 12));
        private int orderWrites;
        private final List<Boolean> deleteDecisions = new ArrayList<>();

        private FacadeStub(LearningEventSource events) {
            super(new StubDALFacade(), events);
            questions.put(FIRST, question(FIRST, 2));
            questions.put(SECOND, question(SECOND, 4));
        }

        @Override
        public List<UC1ChapterDTO> listChapters() {
            return Collections.singletonList(new UC1ChapterDTO(CHAPTER, "پہلا باب"));
        }

        @Override
        public boolean isPersianTypingEnabled(int chapterId) {
            return chapterId == CHAPTER;
        }

        @Override
        public List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId) {
            List<UC9PersianTypingQuestionDTO> result = new ArrayList<>();
            for (int questionId : order) {
                UC9PersianTypingQuestionDTO question = questions.get(questionId);
                if (question != null) {
                    result.add(question);
                }
            }
            return result;
        }

        @Override
        public UC9PersianTypingQuestionDTO getPersianTypingQuestion(int chapterId, int questionId) {
            assertEquals(CHAPTER, chapterId);
            return questions.get(questionId);
        }

        @Override
        public List<Integer> getQuestionOrder(int chapterId) {
            return new ArrayList<>(order);
        }

        @Override
        public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
            assertEquals(CHAPTER, chapterId);
            order = new ArrayList<>(questionIds);
            orderWrites++;
        }

        @Override
        public void deletePersianTypingQuestion(int chapterId, int questionId, boolean confirmed) {
            assertEquals(CHAPTER, chapterId);
            deleteDecisions.add(confirmed);
            if (confirmed) {
                questions.remove(questionId);
                order.remove(Integer.valueOf(questionId));
            }
        }
    }
}
