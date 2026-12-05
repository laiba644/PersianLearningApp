package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import edu.persianlearningapp.client.IClientBusinessFacade;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.shared.DTO.ExerciseChoiceDTO;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;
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

class UC11ExerciseAttemptUITest {

    private <T extends Component> List<T> components(Component root, Class<T> type) {
        List<T> found = new ArrayList<>();
        if (type.isInstance(root)) {
            found.add(type.cast(root));
        }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                found.addAll(components(child, type));
            }
        }
        return found;
    }

    private JButton button(UC11ExerciseAttemptUI ui, String text) {
        return components(ui, JButton.class).stream()
                .filter(b -> text.equals(b.getText()))
                .findFirst()
                .orElseThrow(AssertionError::new);
    }

    private JTextArea answer(UC11ExerciseAttemptUI ui) {
        return components(ui, JTextArea.class).stream()
                .filter(JTextArea::isEditable)
                .findFirst()
                .orElseThrow(AssertionError::new);
    }

    private boolean hasLabel(UC11ExerciseAttemptUI ui, String text) {
        return components(ui, JLabel.class).stream()
                .anyMatch(l -> text.equals(l.getText()));
    }

    private ExercisePresentationDTO presentation() {
        ExerciseQuestionPresentationDTO mcq = ExerciseQuestionPresentationDTO.forMultipleChoice(
                1, 1, "سوال", 1,
                Arrays.asList(new ExerciseChoiceDTO(1, "آب"), new ExerciseChoiceDTO(2, "نان")));
        ExerciseQuestionPresentationDTO matching = ExerciseQuestionPresentationDTO.forMatching(
                2, 1, "جوڑے", 2,
                Arrays.asList(new ExerciseChoiceDTO(10, "آب"), new ExerciseChoiceDTO(20, "نان")),
                Arrays.asList(new ExerciseChoiceDTO(100, "پانی"), new ExerciseChoiceDTO(200, "روٹی")));
        ExerciseQuestionPresentationDTO completion = ExerciseQuestionPresentationDTO.forTypedAnswer(
                3, 1, ExerciseTypeEnum.SENTENCE_COMPLETION, "من ___ دارم", 3);
        ExerciseQuestionPresentationDTO translation = ExerciseQuestionPresentationDTO.forTypedAnswer(
                4, 1, ExerciseTypeEnum.TRANSLATION, "سلام", 4);
        ExerciseQuestionPresentationDTO typing = ExerciseQuestionPresentationDTO.forTypedAnswer(
                5, 1, ExerciseTypeEnum.PERSIAN_TYPING, "فارسی لکھیں", 5);

        return new ExercisePresentationDTO(
                "ex-1", 1, "باب",
                Arrays.asList(mcq, matching, completion, translation, typing));
    }

    private UC12ResultsDTO sampleResults() {
        UC12QuestionFeedbackDTO fb = UC12QuestionFeedbackDTO.builder()
                .questionId(1)
                .exerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE)
                .prompt("سوال")
                .learnerAnswer("آب")
                .modelAnswer("آب")
                .score(100.0)
                .status(QuestionResultStatusEnum.CORRECT)
                .similarityType(UC12SimilarityTypeEnum.NONE)
                .similarityLabel("")
                .build();
        return UC12ResultsDTO.builder()
                .chapterId(1)
                .overallScore(100.0)
                .questionFeedbacks(Collections.singletonList(fb))
                .correctCount(1)
                .incorrectCount(0)
                .unansweredCount(0)
                .build();
    }

    @Test
    void instructionsChangeForAllFiveQuestionTypes() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI(
                    presentation(), new ClientFacadeStub(), r -> fail("Unexpected submission"));
            String[] labels = {
                    "درست جواب منتخب کریں۔",
                    "ہر لفظ کو اس کے درست معنی سے ملائیں۔",
                    "خالی جگہ پُر کرکے جملہ مکمل کریں۔",
                    "دیے گئے متن کا ترجمہ لکھیں۔",
                    "سوال کے مطابق فارسی میں جواب لکھیں۔"
            };
            for (int i = 0; i < labels.length; i++) {
                assertTrue(hasLabel(ui, labels[i]), labels[i]);
                if (i < 4) {
                    button(ui, "اگلا سوال").doClick();
                }
            }
            assertFalse(button(ui, "اگلا سوال").isEnabled());
        });
    }

    @Test
    void mcqAndMatchingControlsPreserveResponsesAcrossNavigation() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            UC11ExerciseSession session = new UC11ExerciseSession(presentation());
            UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI(
                    session, new ClientFacadeStub(), r -> fail("Unexpected submission"));

            JRadioButton water = components(ui, JRadioButton.class).stream()
                    .filter(b -> "آب".equals(b.getText()))
                    .findFirst()
                    .orElseThrow(AssertionError::new);
            water.doClick();
            assertEquals(Integer.valueOf(1), session.getResponse(1).getSelectedOptionId());

            button(ui, "اگلا سوال").doClick();
            @SuppressWarnings("rawtypes")
            List<JComboBox> combos = components(ui, JComboBox.class);
            assertEquals(2, combos.size());
            combos.get(0).setSelectedIndex(1);
            combos.get(1).setSelectedIndex(2);
            assertEquals(2, session.getResponse(2).getMatchingPairs().size());

            button(ui, "پچھلا سوال").doClick();
            assertTrue(components(ui, JRadioButton.class).stream()
                    .anyMatch(b -> "آب".equals(b.getText()) && b.isSelected()));

            button(ui, "اگلا سوال").doClick();
            assertNotNull(components(ui, JComboBox.class).get(0).getSelectedItem());
        });
    }

    @Test
    void typedControlsRejectEnglishAndMixedPasteButKeepValidAnswers() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            UC11ExerciseSession session = new UC11ExerciseSession(presentation());
            UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI(
                    session, new ClientFacadeStub(), r -> fail("Unexpected submission"));
            button(ui, "اگلا سوال").doClick();
            button(ui, "اگلا سوال").doClick();
            for (int id = 3; id <= 5; id++) {
                JTextArea input = answer(ui);
                input.setText("سلام");
                input.append(" Hello");
                assertEquals("سلام", input.getText());
                input.selectAll();
                input.replaceSelection("سلام Hello");
                assertEquals("سلام", input.getText());
                assertEquals("سلام", session.getResponse(id).getTypedAnswer());
                input.selectAll();
                input.replaceSelection("کتاب 123،");
                assertEquals("کتاب 123،", input.getText());
                input.setText("");
                assertFalse(session.getUnansweredQuestionIds().isEmpty());
                if (id < 5) {
                    button(ui, "اگلا سوال").doClick();
                }
            }
        });
    }

    @Test
    void submitDisablesControlsWhileWaitingAndDeliversResultOnEdt() throws Exception {
        ClientFacadeStub stub = new ClientFacadeStub();
        stub.submitGate = new CountDownLatch(1);
        stub.submitResult = sampleResults();

        CountDownLatch delivered = new CountDownLatch(1);
        AtomicBoolean handlerOnEdt = new AtomicBoolean(false);
        AtomicReference<UC12ResultsDTO> received = new AtomicReference<>();
        AtomicReference<UC11ExerciseAttemptUI> uiRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC11ExerciseSession session = new UC11ExerciseSession(presentation());
            UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI(
                    session,
                    stub,
                    result -> {
                        handlerOnEdt.set(SwingUtilities.isEventDispatchThread());
                        received.set(result);
                        delivered.countDown();
                    },
                    new ConfirmYesPrompter());
            uiRef.set(ui);
            components(ui, JRadioButton.class).get(0).doClick();
            button(ui, "مشق جمع کریں").doClick();

            assertFalse(button(ui, "مشق جمع کریں").isEnabled());
            assertFalse(button(ui, "اگلا سوال").isEnabled());
            assertFalse(button(ui, "پچھلا سوال").isEnabled());
        });

        stub.submitGate.countDown();
        assertTrue(delivered.await(3, TimeUnit.SECONDS));
        assertTrue(handlerOnEdt.get());
        assertNotNull(received.get());
        assertEquals(1, stub.submitCalls);
        assertTrue(stub.lastSubmission.isConfirmed());
        assertEquals("ex-1", stub.lastSubmission.getExerciseId());
        assertEquals(5, stub.lastSubmission.getResponses().size());
    }

    @Test
    void unknownOutcomeShowsWarningPreservesAnswersAndDoesNotRetry() throws Exception {
        ClientFacadeStub stub = new ClientFacadeStub();
        stub.submitException = new RemoteAccessException(
                Category.UNKNOWN_OUTCOME, "نتیجہ معلوم نہیں ہو سکا۔");

        CountDownLatch warningShown = new CountDownLatch(1);
        AtomicBoolean resultDelivered = new AtomicBoolean(false);
        AtomicReference<UC11ExerciseSession> sessionRef = new AtomicReference<>();
        AtomicReference<UC11ExerciseAttemptUI> uiRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC11ExerciseSession session = new UC11ExerciseSession(presentation());
            sessionRef.set(session);
            UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI(
                    session,
                    stub,
                    r -> resultDelivered.set(true),
                    new UC11ExerciseAttemptUI.DialogPrompter() {
                        @Override
                        public int confirm(Component p, String m, String t, int o, int mt) {
                            return JOptionPane.YES_OPTION;
                        }

                        @Override
                        public void showMessage(Component p, String m, String t, int mt) {}

                        @Override
                        public int showOption(Component p, String m, String t, int mt, Object[] opts) {
                            if (mt == JOptionPane.WARNING_MESSAGE) {
                                warningShown.countDown();
                            }
                            return JOptionPane.NO_OPTION;
                        }
                    });
            uiRef.set(ui);
            components(ui, JRadioButton.class).get(0).doClick();
            button(ui, "مشق جمع کریں").doClick();
        });

        assertTrue(warningShown.await(3, TimeUnit.SECONDS));
        assertFalse(resultDelivered.get());
        assertEquals(1, stub.submitCalls);
        assertEquals(Integer.valueOf(1), sessionRef.get().getResponse(1).getSelectedOptionId());
        SwingUtilities.invokeAndWait(() -> {
            UC11ExerciseAttemptUI ui = uiRef.get();
            assertTrue(button(ui, "مشق جمع کریں").isEnabled());
            button(ui, "اگلا سوال").doClick();
            assertTrue(hasLabel(ui, "پچھلی کوشش کا نتیجہ معلوم نہیں ہو سکا۔"));
        });
    }

    @ParameterizedTest
    @EnumSource(value = Category.class, names = {"TRANSPORT", "UNKNOWN_OUTCOME"})
    void reconnectPreservesTheAnswerAndDoesNotSubmitAgain(Category category) throws Exception {
        ClientFacadeStub stub = new ClientFacadeStub();
        stub.submitException = new RemoteAccessException(category, "رابطہ منقطع ہو گیا۔");
        CountDownLatch readyAfterReconnect = new CountDownLatch(1);
        AtomicBoolean resultDelivered = new AtomicBoolean();
        AtomicReference<UC11ExerciseSession> sessionRef = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            UC11ExerciseSession session = new UC11ExerciseSession(presentation());
            sessionRef.set(session);
            UC11ExerciseAttemptUI ui = new UC11ExerciseAttemptUI(session, stub,
                    result -> resultDelivered.set(true), new ConfirmYesPrompter() {
                        @Override
                        public int showOption(Component parent, String message, String title, int messageType,
                                Object[] options) {
                            assertEquals("دوبارہ جڑیں", options[0]);
                            return JOptionPane.YES_OPTION;
                        }
                    });
            JButton submit = button(ui, "مشق جمع کریں");
            submit.addPropertyChangeListener("enabled", event -> {
                if (Boolean.TRUE.equals(event.getNewValue()) && stub.reconnectCalls.get() == 1) {
                    readyAfterReconnect.countDown();
                }
            });
            components(ui, JRadioButton.class).get(0).doClick();
            submit.doClick();
        });

        assertTrue(readyAfterReconnect.await(3, TimeUnit.SECONDS));
        assertEquals(1, stub.reconnectCalls.get());
        assertEquals(1, stub.submitCalls);
        assertFalse(resultDelivered.get());
        assertEquals(Integer.valueOf(1), sessionRef.get().getResponse(1).getSelectedOptionId());
    }

    private static class ConfirmYesPrompter implements UC11ExerciseAttemptUI.DialogPrompter {
        @Override
        public int confirm(Component parent, String message, String title, int optionType, int messageType) {
            return JOptionPane.YES_OPTION;
        }

        @Override
        public void showMessage(Component parent, String message, String title, int messageType) {
        }

        @Override
        public int showOption(Component parent, String message, String title, int messageType, Object[] options) {
            return JOptionPane.NO_OPTION;
        }
    }

    private static final class ClientFacadeStub implements IClientBusinessFacade {
        CountDownLatch submitGate;
        UC12ResultsDTO submitResult;
        RemoteAccessException submitException;
        int submitCalls;
        ExerciseSubmissionDTO lastSubmission;
        final AtomicInteger reconnectCalls = new AtomicInteger();

        @Override
        public UC12ResultsDTO submitExercise(ExerciseSubmissionDTO submission) {
            submitCalls++;
            lastSubmission = submission;
            if (submitGate != null) {
                try {
                    submitGate.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (submitException != null) {
                throw submitException;
            }
            return submitResult;
        }

        @Override public void reconnect() { reconnectCalls.incrementAndGet(); }
        @Override public int createChapter(String title) { return 0; }
        @Override public List<UC1ChapterDTO> listChapters() { return Collections.emptyList(); }
        @Override public UC1ChapterDTO getChapter(int chapterId) { return null; }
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
        @Override public boolean isTranslationEnabled(int chapterId) { return false; }
        @Override public List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC8TranslationQuestionDTO getTranslationQuestion(int questionId) { return null; }
        @Override public int addTranslationQuestion(UC8TranslationQuestionDTO question) { return 0; }
        @Override public void updateTranslationQuestion(UC8TranslationQuestionDTO question) {}
        @Override public void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public boolean isPersianTypingEnabled(int chapterId) { return false; }
        @Override public List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC9PersianTypingQuestionDTO getPersianTypingQuestion(int chapterId, int questionId) { return null; }
        @Override public int addPersianTypingQuestion(UC9PersianTypingQuestionDTO question) { return 0; }
        @Override public void updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {}
        @Override public void deletePersianTypingQuestion(int chapterId, int questionId, boolean confirmed) {}
        @Override public int createMCQ(UC5MultipleChoiceQuestionDTO question) { return 0; }
        @Override public List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId) { return Collections.emptyList(); }
        @Override public UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId) { return null; }
        @Override public void updateMCQ(UC5MultipleChoiceQuestionDTO question) {}
        @Override public void deleteMCQ(int chapterId, int questionId, boolean confirmed) {}
        @Override public ExercisePresentationDTO startExercise(int chapterId) { return null; }
    }
}
