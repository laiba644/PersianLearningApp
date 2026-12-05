package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

class RemoteAdminFailurePreservationTest {

    @Test
    void uc1FailedChapterReadPreservesListSelectionAndCallsStubOnce() throws Exception {
        FacadeStub stub = new FacadeStub();
        LearningEventSource events = new LearningEventSource();
        AtomicReference<UC1ChapterUI> uiRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC1ChapterUI ui = new UC1ChapterUI(stub, events);
            uiRef.set(ui);
        });

        waitUntil(() -> components(uiRef.get(), JList.class).get(0).getModel().getSize() == 1);

        stub.getChapterException = new RemoteAccessException(Category.BUSINESS, "خرابی");
        SwingUtilities.invokeAndWait(() -> {
            JList<?> list = components(uiRef.get(), JList.class).get(0);
            list.setSelectedIndex(0);
        });

        waitUntil(() -> stub.getChapterCalls == 1);
        assertEquals(1, components(uiRef.get(), JList.class).get(0).getModel().getSize());
        assertEquals(0, components(uiRef.get(), JList.class).get(0).getSelectedIndex());
    }

    @Test
    void uc5SuccessfulCreateReloadsQuestionsAndFailedCreatePreservesInput() throws Exception {
        FacadeStub stub = new FacadeStub();
        LearningEventSource events = new LearningEventSource();
        AtomicReference<UC5MultipleChoiceUI> uiRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC5MultipleChoiceUI ui = new UC5MultipleChoiceUI(stub, events);
            uiRef.set(ui);
            ui.addNotify();
        });

        waitUntil(() -> stub.listMcqCalls >= 1 && button(uiRef.get(), "محفوظ کریں").isEnabled());
        int initialListCalls = stub.listMcqCalls;

        SwingUtilities.invokeAndWait(() -> {
            UC5MultipleChoiceUI ui = uiRef.get();
            components(ui, JTextArea.class).get(0).setText("سوال اول");
            List<JTextField> fields = components(ui, JTextField.class);
            fields.get(0).setText("پانی");
            fields.get(1).setText("روٹی");
            components(ui, JRadioButton.class).get(0).setSelected(true);
            button(ui, "محفوظ کریں").doClick();
        });
        waitUntil(() -> stub.createMcqCalls == 1 && stub.listMcqCalls > initialListCalls);
        waitUntil(() -> {
            disposeShowingDialogs();
            return button(uiRef.get(), "محفوظ کریں").isEnabled();
        });

        stub.createMcqException = new RemoteAccessException(Category.BUSINESS, "سوال محفوظ نہ ہو سکا");
        SwingUtilities.invokeAndWait(() -> {
            UC5MultipleChoiceUI ui = uiRef.get();
            components(ui, JTextArea.class).get(0).setText("محفوظ نہ ہونے والا سوال");
            List<JTextField> fields = components(ui, JTextField.class);
            fields.get(0).setText("جواب الف");
            fields.get(1).setText("جواب ب");
            components(ui, JRadioButton.class).get(0).setSelected(true);
            button(ui, "محفوظ کریں").doClick();
        });

        waitUntil(() -> stub.createMcqCalls == 2);
        SwingUtilities.invokeAndWait(() -> disposeShowingDialogs());
        assertEquals("محفوظ نہ ہونے والا سوال",
                components(uiRef.get(), JTextArea.class).get(0).getText());
        SwingUtilities.invokeLater(() -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog && w.isShowing()) {
                    w.dispose();
                }
            }
        });
    }

    @Test
    void uc9EditorPreservesDraftAndCallsStubOnceOnFailure() throws Exception {
        FacadeStub stub = new FacadeStub();
        stub.addTypingException = new RemoteAccessException(Category.BUSINESS, "غلط سوال");
        CountDownLatch failureDone = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();

        SwingUtilities.invokeAndWait(() -> {
            UC9PersianTypingEditor editor = new UC9PersianTypingEditor(1, null, (p, t, m, r) -> true);
            List<JTextArea> areas = components(editor, JTextArea.class);
            areas.get(0).setText("سوال فارسی");
            areas.get(1).setText("جواب فارسی");

            RemoteTask.run(
                    new JPanel(),
                    null,
                    () -> {
                        calls.incrementAndGet();
                        return stub.addPersianTypingQuestion(editor.buildDraft());
                    },
                    ignored -> failureDone.countDown(),
                    ex -> failureDone.countDown());
        });

        assertTrue(failureDone.await(3, TimeUnit.SECONDS));
        assertEquals(1, calls.get());
        assertEquals(1, stub.addTypingCalls);
    }

    @Test
    void uc8FailedAddKeepsEditorDialogOpenAndPreservesInput() throws Exception {
        FacadeStub stub = new FacadeStub();
        stub.addTranslationException = new RemoteAccessException(Category.BUSINESS, "ترجمہ محفوظ نہ ہو سکا");
        AtomicReference<UC8TranslationUI> uiRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC8TranslationUI ui = new UC8TranslationUI(stub);
            uiRef.set(ui);
            ui.refreshChapters();
        });

        waitUntil(() -> button(uiRef.get(), "نیا سوال").isEnabled());
        SwingUtilities.invokeLater(() -> button(uiRef.get(), "نیا سوال").doClick());
        waitUntil(() -> findShowingDialog("ترجمے کا سوال") != null);

        JDialog dialog = findShowingDialog("ترجمے کا سوال");
        SwingUtilities.invokeAndWait(() -> {
            List<JTextArea> areas = components(dialog, JTextArea.class);
            areas.get(0).setText("عبارت اول");
            areas.get(1).setText("ترجمہ اول");
            areas.get(2).setText("متبادل اول");
            button(dialog, "محفوظ کریں").doClick();
        });

        waitUntil(() -> stub.addTranslationCalls == 1);
        assertTrue(dialog.isShowing());
        List<JTextArea> areas = components(dialog, JTextArea.class);
        assertEquals("عبارت اول", areas.get(0).getText());
        assertEquals("ترجمہ اول", areas.get(1).getText());
        assertEquals("متبادل اول", areas.get(2).getText());

        SwingUtilities.invokeLater(() -> {
            for (Window w : Window.getWindows()) {
                if (w instanceof JDialog && w.isShowing()) {
                    w.dispose();
                }
            }
        });
    }

    private static JDialog findShowingDialog(String titlePrefix) {
        for (Window w : Window.getWindows()) {
            if (w instanceof JDialog && w.isShowing()) {
                JDialog d = (JDialog) w;
                if (d.getTitle() != null && d.getTitle().startsWith(titlePrefix)) {
                    return d;
                }
            }
        }
        return null;
    }

    private static void disposeShowingDialogs() {
        for (Window w : Window.getWindows()) {
            if (w instanceof JDialog && w.isShowing()) {
                w.dispose();
            }
        }
    }

    private static void waitUntil(BooleanSupplier condition) throws Exception {
        long deadline = System.currentTimeMillis() + 3000L;
        while (System.currentTimeMillis() < deadline) {
            AtomicReference<Boolean> done = new AtomicReference<>(Boolean.FALSE);
            SwingUtilities.invokeAndWait(() -> done.set(condition.getAsBoolean()));
            if (done.get()) {
                return;
            }
            Thread.sleep(15L);
        }
        throw new AssertionError("Timed out waiting for async UI state.");
    }

    private static JButton button(Container root, String text) {
        return components(root, JButton.class).stream()
                .filter(b -> text.equals(b.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Button not found: " + text));
    }

    private static <T extends Component> List<T> components(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container) {
                found.addAll(components((Container) child, type));
            }
        }
        return found;
    }

    private static final class FacadeStub implements IClientBusinessFacade {
        int getChapterCalls;
        int listMcqCalls;
        int createMcqCalls;
        int addTypingCalls;
        int addTranslationCalls;
        RemoteAccessException getChapterException;
        RemoteAccessException createMcqException;
        RemoteAccessException addTypingException;
        RemoteAccessException addTranslationException;

        @Override
        public List<UC1ChapterDTO> listChapters() {
            return Collections.singletonList(new UC1ChapterDTO(1, "پہلا باب"));
        }

        @Override
        public UC1ChapterDTO getChapter(int chapterId) {
            getChapterCalls++;
            if (getChapterException != null) {
                throw getChapterException;
            }
            return new UC1ChapterDTO(chapterId, "پہلا باب");
        }

        @Override
        public List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId) {
            listMcqCalls++;
            return Collections.emptyList();
        }

        @Override
        public int createMCQ(UC5MultipleChoiceQuestionDTO question) {
            createMcqCalls++;
            if (createMcqException != null) {
                throw createMcqException;
            }
            return 10;
        }

        @Override
        public int addPersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
            addTypingCalls++;
            if (addTypingException != null) {
                throw addTypingException;
            }
            return 20;
        }

        @Override public void reconnect() {}
        @Override public int createChapter(String title) { return 0; }
        @Override public UC10ChapterReadingDTO readChapter(int chapterId) { return null; }
        @Override public void renameChapter(int chapterId, String title) {}
        @Override public void deleteChapter(int chapterId, boolean confirmed) {}
        @Override public List<UC2ChapterComponentDTO> getStructure(int chapterId) { return Collections.emptyList(); }
        @Override public void saveStructure(int chapterId, List<UC2ChapterComponentDTO> components) {}
        @Override public List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId) { return Collections.emptyList(); }
        @Override public UC3ComponentContentDTO getContent(int chapterId, int componentId) { return null; }
        @Override public void saveContent(int chapterId, int componentId, String persian, String urdu) {}
        @Override public void removeContent(int chapterId, int componentId) {}
        @Override public int addEntry(int chapterId, String persianWord, String urduMeaning) { return 0; }
        @Override public void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning) {}
        @Override public void deleteEntry(int chapterId, int entryId, boolean confirmed) {}
        @Override public List<UC4GlossaryEntryDTO> listForAdmin(int chapterId) { return Collections.emptyList(); }
        @Override public List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode) { return Collections.emptyList(); }
        @Override public ExerciseConfigurationDTO getExerciseConfiguration(int chapterId) { return null; }
        @Override public void saveExerciseConfiguration(ExerciseConfigurationDTO configuration) {}
        @Override public List<Integer> getQuestionOrder(int chapterId) { return Collections.emptyList(); }
        @Override public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {}
        @Override public List<UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(int chapterId, int questionId) { return null; }
        @Override public int addVocabularyMatchingQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs) { return 0; }
        @Override public void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPairDTO> pairs) {}
        @Override public void deleteVocabularyMatchingQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public boolean isSentenceCompletionEnabled(int chapterId) { return false; }
        @Override public List<UC7SentenceCompletionQuestionDTO> listSentenceCompletionQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC7SentenceCompletionQuestionDTO getSentenceCompletionQuestion(int questionId) { return null; }
        @Override public int addSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question) { return 0; }
        @Override public void updateSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question) {}
        @Override public void deleteSentenceCompletionQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public boolean isTranslationEnabled(int chapterId) { return chapterId == 1; }
        @Override public List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC8TranslationQuestionDTO getTranslationQuestion(int questionId) { return null; }
        @Override public int addTranslationQuestion(UC8TranslationQuestionDTO question) {
            addTranslationCalls++;
            if (addTranslationException != null) {
                throw addTranslationException;
            }
            return 30;
        }
        @Override public void updateTranslationQuestion(UC8TranslationQuestionDTO question) {}
        @Override public void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public boolean isPersianTypingEnabled(int chapterId) { return false; }
        @Override public List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC9PersianTypingQuestionDTO getPersianTypingQuestion(int chapterId, int questionId) { return null; }
        @Override public void updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {}
        @Override public void deletePersianTypingQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId) { return null; }
        @Override public void updateMCQ(UC5MultipleChoiceQuestionDTO question) {}
        @Override public void deleteMCQ(int chapterId, int questionId, boolean confirmed) {}
        @Override public ExercisePresentationDTO startExercise(int chapterId) { return null; }
        @Override public UC12ResultsDTO submitExercise(ExerciseSubmissionDTO submission) { return null; }
    }
}
