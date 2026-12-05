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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.client.IClientBusinessFacade;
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
        LearningEventSource events = new LearningEventSource();
        FacadeStub facade = new FacadeStub(events);
        AtomicReference<UC9PersianTypingUI> panelRef = new AtomicReference<>();
        AtomicReference<JTable> tableRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC9PersianTypingUI panel = new UC9PersianTypingUI(facade, events, new ConfirmationStub());
            panelRef.set(panel);
            tableRef.set(components(panel, JTable.class).get(0));
            panel.refreshChapters();
        });

        waitUntil(() -> tableRef.get().getRowCount() == 2);

        SwingUtilities.invokeAndWait(() -> {
            JTable table = tableRef.get();
            assertEquals(1, table.getValueAt(0, 0));
            assertEquals(2, table.getValueAt(1, 0));
            table.setRowSelectionInterval(0, 0);
            assertFalse(button(panelRef.get(), "اوپر").isEnabled());
            assertTrue(button(panelRef.get(), "نیچے").isEnabled());

            facade.order = new ArrayList<>(Arrays.asList(12, FIRST, 11, SECOND, 10));
            button(panelRef.get(), "نیچے").doClick(0);
        });

        waitUntil(() -> tableRef.get().getRowCount() == 2
                && button(panelRef.get(), "نیچے").isEnabled()
                && components(panelRef.get(), JLabel.class).stream()
                        .anyMatch(label -> String.valueOf(label.getText()).contains("ترتیب بدل گئی ہے")));
        assertEquals(0, facade.orderWrites);

        SwingUtilities.invokeAndWait(() -> button(panelRef.get(), "نیچے").doClick(0));

        waitUntil(() -> facade.orderWrites == 1 && tableRef.get().getSelectedRow() == 1);
        assertEquals(Arrays.asList(12, SECOND, 11, FIRST, 10), facade.order);
    }

    @Test
    void questionDeletionPreviewsTheAnswersAndRespectsConfirmation() throws Exception {
        LearningEventSource events = new LearningEventSource();
        FacadeStub facade = new FacadeStub(events);
        ConfirmationStub confirmation = new ConfirmationStub();
        AtomicReference<UC9PersianTypingUI> panelRef = new AtomicReference<>();
        AtomicReference<JTable> tableRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC9PersianTypingUI panel = new UC9PersianTypingUI(facade, events, confirmation);
            panelRef.set(panel);
            tableRef.set(components(panel, JTable.class).get(0));
            panel.refreshChapters();
        });

        waitUntil(() -> tableRef.get().getRowCount() == 2);

        SwingUtilities.invokeAndWait(() -> {
            tableRef.get().setRowSelectionInterval(0, 0);
            button(panelRef.get(), "سوال حذف کریں").doClick(0);
        });

        waitUntil(() -> facade.deleteDecisions.size() == 1
                && button(panelRef.get(), "سوال حذف کریں").isEnabled());
        assertEquals(8, confirmation.rows);
        assertTrue(confirmation.preview.contains("نام چیست؟"));
        assertTrue(confirmation.preview.contains("کتاب"));
        assertTrue(confirmation.preview.contains("دفتر"));
        assertEquals(Collections.singletonList(false), facade.deleteDecisions);
        assertEquals(2, tableRef.get().getRowCount());

        SwingUtilities.invokeAndWait(() -> {
            confirmation.accept = true;
            button(panelRef.get(), "سوال حذف کریں").doClick(0);
        });

        waitUntil(() -> facade.deleteDecisions.size() == 2 && tableRef.get().getRowCount() == 1);
        assertEquals(Arrays.asList(false, true), facade.deleteDecisions);
        assertFalse(facade.questions.containsKey(FIRST));
        assertEquals(1, tableRef.get().getValueAt(0, 0));
        assertEquals(Arrays.asList(10, 11, SECOND, 12), facade.order);
    }

    private static void waitUntil(BooleanSupplier condition) throws Exception {
        long deadline = System.currentTimeMillis() + 3000L;
        while (System.currentTimeMillis() < deadline) {
            AtomicBoolean done = new AtomicBoolean(false);
            SwingUtilities.invokeAndWait(() -> done.set(condition.getAsBoolean()));
            if (done.get()) {
                return;
            }
            Thread.sleep(15L);
        }
        throw new AssertionError("Timed out waiting for async UI update.");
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

    private static final class FacadeStub implements IClientBusinessFacade {
        private final Map<Integer, UC9PersianTypingQuestionDTO> questions = new HashMap<>();
        private List<Integer> order = new ArrayList<>(Arrays.asList(10, FIRST, 11, SECOND, 12));
        private int orderWrites;
        private final List<Boolean> deleteDecisions = new ArrayList<>();

        private FacadeStub(LearningEventSource events) {
            questions.put(FIRST, question(FIRST, 2));
            questions.put(SECOND, question(SECOND, 4));
        }

        @Override public void reconnect() {}
        @Override public int createChapter(String title) { return 0; }
        @Override public UC1ChapterDTO getChapter(int chapterId) { return null; }
        @Override public edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO readChapter(int chapterId) { return null; }
        @Override public void renameChapter(int chapterId, String title) {}
        @Override public void deleteChapter(int chapterId, boolean confirmed) {}
        @Override public List<edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO> getStructure(int chapterId) { return Collections.emptyList(); }
        @Override public void saveStructure(int chapterId, List<edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO> components) {}
        @Override public List<edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO> listConfiguredComponents(int chapterId) { return Collections.emptyList(); }
        @Override public edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO getContent(int chapterId, int componentId) { return null; }
        @Override public void saveContent(int chapterId, int componentId, String persian, String urdu) {}
        @Override public void removeContent(int chapterId, int componentId) {}
        @Override public int addEntry(int chapterId, String persianWord, String urduMeaning) { return 0; }
        @Override public void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning) {}
        @Override public void deleteEntry(int chapterId, int entryId, boolean confirmed) {}
        @Override public List<edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO> listForAdmin(int chapterId) { return Collections.emptyList(); }
        @Override public List<edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO> listForLearner(int chapterId, edu.persianlearningapp.shared.DTO.LearningMode mode) { return Collections.emptyList(); }
        @Override public edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO getExerciseConfiguration(int chapterId) { return null; }
        @Override public void saveExerciseConfiguration(edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO configuration) {}
        @Override public List<edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(int chapterId, int questionId) { return null; }
        @Override public int addVocabularyMatchingQuestion(int chapterId, String prompt, List<edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO> pairs) { return 0; }
        @Override public void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt, List<edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO> pairs) {}
        @Override public void deleteVocabularyMatchingQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public boolean isSentenceCompletionEnabled(int chapterId) { return false; }
        @Override public List<edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO> listSentenceCompletionQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO getSentenceCompletionQuestion(int questionId) { return null; }
        @Override public int addSentenceCompletionQuestion(edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO question) { return 0; }
        @Override public void updateSentenceCompletionQuestion(edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO question) {}
        @Override public void deleteSentenceCompletionQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public boolean isTranslationEnabled(int chapterId) { return false; }
        @Override public List<edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO getTranslationQuestion(int questionId) { return null; }
        @Override public int addTranslationQuestion(edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO question) { return 0; }
        @Override public void updateTranslationQuestion(edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO question) {}
        @Override public void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public int addPersianTypingQuestion(UC9PersianTypingQuestionDTO question) { return 0; }
        @Override public void updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {}
        @Override public int createMCQ(edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO question) { return 0; }
        @Override public List<edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId) { return Collections.emptyList(); }
        @Override public edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId) { return null; }
        @Override public void updateMCQ(edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO question) {}
        @Override public void deleteMCQ(int chapterId, int questionId, boolean confirmed) {}
        @Override public edu.persianlearningapp.shared.DTO.ExercisePresentationDTO startExercise(int chapterId) { return null; }
        @Override public edu.persianlearningapp.shared.DTO.UC12ResultsDTO submitExercise(edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO submission) { return null; }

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
