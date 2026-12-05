package edu.persianlearningapp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.rmi.registry.LocateRegistry;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import edu.persianlearningapp.business.BusinessFacade;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.business.UC12ResultsBO;
import edu.persianlearningapp.client.BusinessFacadeRmiClient;
import edu.persianlearningapp.dao.mysql.DatabaseConnection;
import edu.persianlearningapp.dao.mysql.MySQLDAOFactory;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.DTO.ComponentType;
import edu.persianlearningapp.shared.DTO.ExerciseChoiceDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

@EnabledIfSystemProperty(named = "wp04.parity.serverConfig", matches = ".+")
@Timeout(30)
class Wp04RmiParityIntegrationTest {
    private static final double SCORE_TOLERANCE = 0.000001;
    private static final String LESSON = ComponentType.LESSON_TEXT.name();
    private static final String GRAMMAR = ComponentType.GRAMMAR_OR_LANGUAGE_NOTE.name();

    private static RemoteBusinessFacade remote;
    private static BusinessFacadeRmiClient client;
    private static IBusinessFacade local;

    @BeforeAll
    static void connectToTestServer() throws Exception {
        ServerConfig config = ServerConfig.load(new String[]{System.getProperty("wp04.parity.serverConfig")});
        client = new BusinessFacadeRmiClient(config.host, config.registryPort, config.serviceName);
        client.reconnect();
        remote = (RemoteBusinessFacade) LocateRegistry.getRegistry(config.host, config.registryPort)
                .lookup(config.serviceName);

        DatabaseConnection.configure(config.databaseUrl, config.databaseUser, config.databasePassword);
        local = new BusinessFacade(new MySQLDAOFactory().createDALFacade(), new LearningEventSource());
    }

    @AfterAll
    static void closeLocalDatabaseConnection() throws SQLException {
        DatabaseConnection.close();
    }

    @Test
    @DisplayName("UC-01 creates, lists, renames and deletes chapters through RMI")
    void chapterManagement() {
        try (TestChapter chapter = new TestChapter()) {
            int id = chapter.id;
            assertTrue(client.listChapters().stream().anyMatch(item -> item.getId() == id));
            assertEquals(chapter.title, client.getChapter(id).getTitle());

            String updated = "ویرایش " + chapter.title;
            client.renameChapter(id, updated);
            assertEquals(updated, client.getChapter(id).getTitle());
            assertEquals(updated, local.getChapter(id).getTitle());

            client.deleteChapter(id, false);
            assertEquals(updated, client.getChapter(id).getTitle());
            chapter.delete();
            assertFalse(client.listChapters().stream().anyMatch(item -> item.getId() == id));
        }
    }

    @Test
    @DisplayName("UC-02 to UC-04 and UC-10 manage and read ordered lesson content and glossary through RMI")
    void chapterMaterialsAndReading() {
        try (TestChapter chapter = new TestChapter()) {
            int id = chapter.id;
            client.getStructure(id);
            client.saveStructure(id, Arrays.asList(component(id, LESSON, 1), component(id, GRAMMAR, 2)));
            assertEquals(Arrays.asList(LESSON, GRAMMAR), componentTypes(client.getStructure(id)));
            client.saveStructure(id, Arrays.asList(component(id, LESSON, 2), component(id, GRAMMAR, 1)));
            List<UC2ChapterComponentDTO> structure = client.getStructure(id);
            assertEquals(Arrays.asList(GRAMMAR, LESSON), componentTypes(structure));
            int lesson = structure.get(1).getId();
            assertEquals(componentTypes(structure), componentTypes(client.listConfiguredComponents(id)));

            client.saveContent(id, lesson, "امروز هوا خوب است", "آج موسم اچھا ہے");
            assertEquals("امروز هوا خوب است", client.getContent(id, lesson).getPersianContent());
            client.saveContent(id, lesson, "آسمان آبی است", "آسمان نیلا ہے");
            assertEquals("آسمان نیلا ہے", client.getContent(id, lesson).getUrduContent());

            client.listForAdmin(id);
            int entryId = client.addEntry(id, "آسمان", "فلک");
            assertGlossaryEntry(entryId, "فلک", client.listForAdmin(id));
            client.editEntry(id, entryId, "آسمان", "آسمان");
            assertGlossaryEntry(entryId, "آسمان", client.listForAdmin(id));

            UC10ChapterReadingDTO reading = client.readChapter(id);
            UC10ChapterReadingDTO localReading = local.readChapter(id);
            assertEquals(chapter.title, reading.getChapter().getTitle());
            assertEquals(localReading.getChapter().getTitle(), reading.getChapter().getTitle());
            assertEquals(Arrays.asList(GRAMMAR, LESSON), reading.getSections().stream()
                    .map(section -> section.getComponent().getComponentType()).collect(Collectors.toList()));
            assertNull(reading.getSections().get(0).getContent());
            UC3ComponentContentDTO lessonContent = reading.getSections().get(1).getContent();
            assertEquals("آسمان آبی است", lessonContent.getPersianContent());
            assertEquals("آسمان نیلا ہے", lessonContent.getUrduContent());
            assertEquals(localReading.getSections().get(1).getContent().getPersianContent(),
                    lessonContent.getPersianContent());
            assertGlossaryEntry(entryId, "آسمان", reading.getGlossaryEntries());

            client.listForAdmin(id);
            client.deleteEntry(id, entryId, false);
            assertGlossaryEntry(entryId, "آسمان", client.listForAdmin(id));
            client.deleteEntry(id, entryId, true);
            assertTrue(client.listForAdmin(id).isEmpty());
            client.getContent(id, lesson);
            client.removeContent(id, lesson);
            assertNull(client.getContent(id, lesson));
        }
    }

    @Test
    @DisplayName("UC-05 manages multiple-choice questions and question order through RMI")
    void multipleChoiceAuthoring() throws Exception {
        McqWriteRmiCheck.verify(remote);
    }

    @Test
    @DisplayName("UC-06 to UC-09 manage matching, completion, translation and Persian typing through RMI")
    void otherQuestionAuthoring() throws Exception {
        QuestionBankWriteRmiCheck.verify(remote, "____");
    }

    @ParameterizedTest(name = "UC-11 and UC-12 preserve local scoring and feedback for {0} answers")
    @ValueSource(strings = {"full", "partial", "near-miss", "unanswered"})
    void exerciseSubmissionAndResultsMatchTheLocalBusinessLogic(String mode) throws Exception {
        try (TestChapter chapter = new TestChapter()) {
            Wp02RmiIntegrationTest.seedQuestions(remote, chapter.id);
            ExercisePresentationDTO presentation = client.startExercise(chapter.id);
            IUC11ExerciseAttemptBO attempt = local.startExercise(chapter.id);
            assertEquals(chapter.id, presentation.getChapterId());
            assertEquals(chapter.title, presentation.getChapterTitle());
            assertEquals(EnumSet.allOf(ExerciseTypeEnum.class), presentation.getQuestions().stream()
                    .map(ExerciseQuestionPresentationDTO::getExerciseType).collect(Collectors.toSet()));
            assertEquals(5, presentation.getQuestions().size());
            assertEquals(attempt.getQuestions().size(), presentation.getQuestions().size());

            ExerciseSubmissionDTO submission = submission(presentation, mode);
            for (int index = 0; index < presentation.getQuestions().size(); index++) {
                ExerciseQuestionPresentationDTO shown = presentation.getQuestions().get(index);
                ExerciseQuestionDTO stored = attempt.getQuestions().get(index);
                assertEquals(stored.getQuestionId(), shown.getQuestionId());
                assertEquals(stored.getExerciseType(), shown.getExerciseType());
                assertEquals(stored.getDisplayOrder(), shown.getDisplayOrder());
                assertEquals(stored.getPrompt(), shown.getPrompt());
                ExerciseQuestionSubmissionDTO answer = submission.getResponses().get(index);
                assertEquals(stored.getQuestionId(), answer.getQuestionId());
                attempt.saveResponse(stored.getQuestionId(), localResponse(shown, answer));
            }

            attempt.requestSubmission();
            UC12ResultsDTO expected = new UC12ResultsBO().prepareResults(attempt.confirmSubmission());
            UC12ResultsDTO received = client.submitExercise(submission);
            assertResultsMatch(expected, received);

            if ("full".equals(mode)) {
                assertEquals(100.0, received.getOverallScore(), SCORE_TOLERANCE);
            } else if ("partial".equals(mode)) {
                assertEquals(60.0, received.getOverallScore(), SCORE_TOLERANCE);
            } else if ("near-miss".equals(mode)) {
                for (UC12QuestionFeedbackDTO feedback : received.getQuestionFeedbacks()) {
                    ExerciseTypeEnum type = feedback.getExerciseType();
                    if (type == ExerciseTypeEnum.TRANSLATION || type == ExerciseTypeEnum.PERSIAN_TYPING) {
                        assertTrue(feedback.getScore() > 0.0 && feedback.getScore() < 100.0, type.name());
                    }
                }
            } else if ("unanswered".equals(mode)) {
                assertEquals(5, received.getUnansweredCount());
                assertEquals(0.0, received.getOverallScore(), SCORE_TOLERANCE);
            }
        }
    }

    private static ExerciseSubmissionDTO submission(ExercisePresentationDTO presentation, String mode) {
        if (!"unanswered".equals(mode)) {
            return Wp02RmiIntegrationTest.submission(presentation, mode);
        }
        List<ExerciseQuestionSubmissionDTO> answers = presentation.getQuestions().stream()
                .map(question -> ExerciseQuestionSubmissionDTO.unanswered(question.getQuestionId()))
                .collect(Collectors.toList());
        return new ExerciseSubmissionDTO(presentation.getExerciseId(), presentation.getChapterId(), true, answers);
    }

    // The local attempt takes matching text. Only the remote request carries the shuffled choice IDs.
    private static ExerciseResponseDTO localResponse(ExerciseQuestionPresentationDTO question,
            ExerciseQuestionSubmissionDTO answer) {
        if (answer.getSelectedOptionId() != null) {
            return ExerciseResponseDTO.forMultipleChoice(answer.getSelectedOptionId());
        }
        if (!answer.getMatchingPairs().isEmpty()) {
            List<ExerciseResponseDTO.MatchingPair> pairs = new ArrayList<>();
            for (ExerciseQuestionSubmissionDTO.MatchingPair pair : answer.getMatchingPairs()) {
                pairs.add(new ExerciseResponseDTO.MatchingPair(choiceText(question.getLeftChoices(), pair.getLeftChoiceId()),
                        choiceText(question.getRightChoices(), pair.getRightChoiceId())));
            }
            return ExerciseResponseDTO.forMatching(pairs);
        }
        return answer.getTypedAnswer() == null ? ExerciseResponseDTO.unanswered()
                : ExerciseResponseDTO.forTypedAnswer(answer.getTypedAnswer());
    }

    private static String choiceText(List<ExerciseChoiceDTO> choices, int choiceId) {
        return choices.stream().filter(choice -> choice.getChoiceId() == choiceId).findFirst()
                .orElseThrow(() -> new AssertionError("Missing choice " + choiceId)).getText();
    }

    private static void assertResultsMatch(UC12ResultsDTO expected, UC12ResultsDTO received) {
        assertEquals(expected.getChapterId(), received.getChapterId());
        assertEquals(expected.getOverallScore(), received.getOverallScore(), SCORE_TOLERANCE);
        assertEquals(expected.getCorrectCount(), received.getCorrectCount());
        assertEquals(expected.getIncorrectCount(), received.getIncorrectCount());
        assertEquals(expected.getUnansweredCount(), received.getUnansweredCount());
        assertEquals(expected.getQuestionFeedbacks().size(), received.getQuestionFeedbacks().size());
        for (int index = 0; index < expected.getQuestionFeedbacks().size(); index++) {
            UC12QuestionFeedbackDTO original = expected.getQuestionFeedbacks().get(index);
            UC12QuestionFeedbackDTO actual = received.getQuestionFeedbacks().get(index);
            assertEquals(original.getQuestionId(), actual.getQuestionId());
            assertEquals(original.getExerciseType(), actual.getExerciseType());
            assertEquals(original.getPrompt(), actual.getPrompt());
            assertEquals(original.getScore(), actual.getScore(), SCORE_TOLERANCE, original.getExerciseType().name());
            assertEquals(original.getStatus(), actual.getStatus());
            assertEquals(original.getLearnerAnswer(), actual.getLearnerAnswer());
            assertEquals(original.getModelAnswer(), actual.getModelAnswer());
            assertEquals(original.getSimilarityType(), actual.getSimilarityType());
            assertEquals(original.getSimilarityLabel(), actual.getSimilarityLabel());
        }
    }

    private static UC2ChapterComponentDTO component(int chapter, String type, int order) {
        return new UC2ChapterComponentDTO(0, chapter, type, order);
    }

    private static List<String> componentTypes(List<UC2ChapterComponentDTO> components) {
        return components.stream().map(UC2ChapterComponentDTO::getComponentType).collect(Collectors.toList());
    }

    private static void assertGlossaryEntry(int id, String meaning, List<UC4GlossaryEntryDTO> entries) {
        assertEquals(1, entries.size());
        assertEquals(id, entries.get(0).getId());
        assertEquals("آسمان", entries.get(0).getPersianWord());
        assertEquals(meaning, entries.get(0).getUrduMeaning());
    }

    private static final class TestChapter implements AutoCloseable {
        private final String title;
        private final int id;
        private boolean deleted;

        TestChapter() {
            StringBuilder name = new StringBuilder("فصل آزمائشی ");
            long number = UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE;
            for (char digit : Long.toString(number).toCharArray()) {
                name.append((char) ('۰' + digit - '0'));
            }
            title = name.toString();
            id = client.createChapter(title);
        }

        void delete() {
            client.getChapter(id);
            client.deleteChapter(id, true);
            deleted = true;
        }

        @Override
        public void close() {
            if (!deleted) {
                delete();
            }
        }
    }
}
