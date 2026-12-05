package edu.persianlearningapp.server;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.rmi.registry.LocateRegistry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import edu.persianlearningapp.dao.mysql.MySQLChapterRevisionDAO;
import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.*;

@EnabledIfSystemProperty(named = "wp02.rmi.integration", matches = "true")
class Wp02RmiIntegrationTest {
    private static final String CORRECT_OPTION = "چهار";
    private static final String WRONG_OPTION = "پنج";
    private static final String COMPLETION = "کتاب";
    private static final String TRANSLATION = "میں ہر روز پانی پیتا ہوں";
    private static final String TYPING = "صبح شما بخیر";
    private static final String ORIGINAL_TITLE = "آزمائشی فصل";

    @Test
    void configuredRegistryReturnsTheExpectedContract() throws Exception {
        assertEquals(ContractVersion.CURRENT, connect().getContractVersion());
    }

    @Test
    void questionBankWritesAndRejectedRevisionRunAgainstMySql() throws Exception {
        QuestionBankWriteRmiCheck.main(new String[]{blank()});
    }

    @Test
    void transactionRollsBackBothContentAndRevisionAfterAPartialWrite() throws Exception {
        RemoteBusinessFacade server = connect();
        String title = uniqueTitle();
        int chapterId = server.createChapter(title);
        try (AutoCloseable cleanup = () -> remove(server, chapterId)) {
            long before = Long.parseLong(server.getChapterRevision(chapterId));
            MySQLChapterRevisionDAO dao = new MySQLChapterRevisionDAO();
            IllegalStateException marker = new IllegalStateException("deliberate test rollback");
            IllegalStateException failure = assertThrows(IllegalStateException.class,
                    () -> dao.writeIfCurrent(chapterId, before, () -> {
                        assertTrue(dao.renameIfCurrent(chapterId, "عنوان دیگری", before + 1),
                                "The title change must happen inside the transaction before it fails");
                        throw marker;
                    }));
            assertSame(marker, failure);
            assertEquals(Long.toString(before), server.getChapterRevision(chapterId));
            assertEquals(title, server.getChapter(chapterId).getTitle());

            server.renameChapter(chapterId, "عنوان تازه " + suffix(), Long.toString(before));
            assertEquals(Long.toString(before + 1), server.getChapterRevision(chapterId));
        }
    }

    @Test
    void mixedExerciseHidesSolutionsThenReturnsPerQuestionAndOverallScores() throws Exception {
        RemoteBusinessFacade server = connect();
        int chapterId = server.createChapter(uniqueTitle());
        try (AutoCloseable cleanup = () -> remove(server, chapterId)) {
            seedQuestions(server, chapterId);
            ExercisePresentationDTO presentation = server.startExercise(chapterId);
            Set<ExerciseTypeEnum> types = EnumSet.noneOf(ExerciseTypeEnum.class);
            assertEquals(5, presentation.getQuestions().size());
            for (ExerciseQuestionPresentationDTO question : presentation.getQuestions()) {
                assertTrue(types.add(question.getExerciseType()));
            }
            assertEquals(EnumSet.of(ExerciseTypeEnum.MULTIPLE_CHOICE,
                    ExerciseTypeEnum.VOCABULARY_MATCHING, ExerciseTypeEnum.SENTENCE_COMPLETION,
                    ExerciseTypeEnum.TRANSLATION, ExerciseTypeEnum.PERSIAN_TYPING), types);

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (ObjectOutputStream stream = new ObjectOutputStream(buffer)) {
                stream.writeObject(presentation);
            }
            String payload = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
            for (String solution : Arrays.asList(COMPLETION, TRANSLATION, TYPING)) {
                assertFalse(payload.contains(solution), "A typed model answer escaped in the start response");
            }
            assertFalse(payload.contains("edu.persianlearningapp.dao."));
            assertFalse(payload.contains("java.sql."));
            assertFalse(payload.contains("UC5AnswerOptionDTO"),
                    "The payload should carry plain choices, without the authoring DTO's correct flag");

            UC12ResultsDTO correct = server.submitExercise(submission(presentation, "full"));
            assertEquals(chapterId, correct.getChapterId());
            assertEquals(5, correct.getQuestionFeedbacks().size());
            for (UC12QuestionFeedbackDTO feedback : correct.getQuestionFeedbacks()) {
                ExerciseTypeEnum type = feedback.getExerciseType();
                QuestionResultStatusEnum expected = type == ExerciseTypeEnum.TRANSLATION
                        || type == ExerciseTypeEnum.PERSIAN_TYPING
                        ? QuestionResultStatusEnum.SIMILARITY : QuestionResultStatusEnum.CORRECT;
                assertEquals(expected, feedback.getStatus(), type.name());
                assertEquals(100.0, feedback.getScore(), 0.000001, type.name());
            }
            assertEquals(100.0, correct.getOverallScore(), 0.000001);

            ExercisePresentationDTO another = server.startExercise(chapterId);
            UC12ResultsDTO partial = server.submitExercise(submission(another, "partial"));
            assertEquals(QuestionResultStatusEnum.INCORRECT, feedback(partial, ExerciseTypeEnum.MULTIPLE_CHOICE).getStatus());
            assertEquals(0.0, feedback(partial, ExerciseTypeEnum.MULTIPLE_CHOICE).getScore(), 0.000001);
            assertEquals(QuestionResultStatusEnum.UNANSWERED, feedback(partial, ExerciseTypeEnum.PERSIAN_TYPING).getStatus());
            assertEquals(0.0, feedback(partial, ExerciseTypeEnum.PERSIAN_TYPING).getScore(), 0.000001);
            for (ExerciseTypeEnum unchanged : Arrays.asList(ExerciseTypeEnum.VOCABULARY_MATCHING,
                    ExerciseTypeEnum.SENTENCE_COMPLETION, ExerciseTypeEnum.TRANSLATION)) {
                assertEquals(feedback(correct, unchanged).getScore(), feedback(partial, unchanged).getScore(), 0.000001);
            }
            assertEquals(60.0, partial.getOverallScore(), 0.000001);

            ExercisePresentationDTO nearMiss = server.startExercise(chapterId);
            UC12ResultsDTO similarity = server.submitExercise(submission(nearMiss, "near-miss"));
            for (ExerciseTypeEnum type : Arrays.asList(ExerciseTypeEnum.TRANSLATION,
                    ExerciseTypeEnum.PERSIAN_TYPING)) {
                double score = feedback(similarity, type).getScore();
                assertTrue(score > 0.0 && score < feedback(correct, type).getScore(),
                        type + " should give lower, non-zero credit for a similar answer");
            }
            RemoteBusinessException replay = assertThrows(RemoteBusinessException.class,
                    () -> server.submitExercise(submission(another, "partial")));
            assertEquals(RemoteFailureTypeEnum.CONFLICT, replay.getFailureType());
        }
    }

    private static void seedQuestions(RemoteBusinessFacade server, int chapter) throws Exception {
        ExerciseConfigurationDTO config = new ExerciseConfigurationDTO(chapter);
        for (ExerciseTypeEnum type : EnumSet.of(ExerciseTypeEnum.MULTIPLE_CHOICE,
                ExerciseTypeEnum.VOCABULARY_MATCHING, ExerciseTypeEnum.SENTENCE_COMPLETION,
                ExerciseTypeEnum.TRANSLATION, ExerciseTypeEnum.PERSIAN_TYPING)) {
            config.addExerciseType(type);
        }
        server.saveExerciseConfiguration(config, server.getChapterRevision(chapter));

        UC5MultipleChoiceQuestionDTO mcq = new UC5MultipleChoiceQuestionDTO.Builder()
                .chapterId(chapter).prompt("دو و دو چند است").build();
        mcq.addOption(new UC5AnswerOptionDTO((short) 0, CORRECT_OPTION, (short) 1, true));
        mcq.addOption(new UC5AnswerOptionDTO((short) 0, WRONG_OPTION, (short) 2, false));
        server.createMCQ(mcq, server.getChapterRevision(chapter));
        server.addVocabularyMatchingQuestion(chapter, "واژه‌ها", Arrays.asList(
                new UC6MatchingPairDTO(0, "آب", "پانی", 1),
                new UC6MatchingPairDTO(0, "نان", "روٹی", 2)), server.getChapterRevision(chapter));
        server.addSentenceCompletionQuestion(new UC7SentenceCompletionQuestionDTO(
                0, chapter, "این یک " + blank() + " است", COMPLETION, 0),
                server.getChapterRevision(chapter));
        server.addTranslationQuestion(new UC8TranslationQuestionDTO(
                0, chapter, "من هر روز آب می نوشم", TRANSLATION, 0),
                server.getChapterRevision(chapter));
        server.addPersianTypingQuestion(new UC9PersianTypingQuestionDTO(
                0, chapter, "عبارت را بنویسید", TYPING, 0),
                server.getChapterRevision(chapter));
    }

    private static ExerciseSubmissionDTO submission(ExercisePresentationDTO presentation, String mode) {
        boolean partial = "partial".equals(mode);
        boolean nearMiss = "near-miss".equals(mode);
        List<ExerciseQuestionSubmissionDTO> responses = new ArrayList<>();
        for (ExerciseQuestionPresentationDTO question : presentation.getQuestions()) {
            int id = question.getQuestionId();
            switch (question.getExerciseType()) {
                case MULTIPLE_CHOICE:
                    responses.add(ExerciseQuestionSubmissionDTO.forMultipleChoice(id,
                            choice(question.getOptions(), partial ? WRONG_OPTION : CORRECT_OPTION)));
                    break;
                case VOCABULARY_MATCHING:
                    responses.add(ExerciseQuestionSubmissionDTO.forMatching(id, Arrays.asList(
                            new ExerciseQuestionSubmissionDTO.MatchingPair(
                                    choice(question.getLeftChoices(), "آب"), choice(question.getRightChoices(), "پانی")),
                            new ExerciseQuestionSubmissionDTO.MatchingPair(
                                    choice(question.getLeftChoices(), "نان"), choice(question.getRightChoices(), "روٹی")))));
                    break;
                case SENTENCE_COMPLETION:
                    responses.add(ExerciseQuestionSubmissionDTO.forTypedAnswer(id, "كتاب"));
                    break;
                case TRANSLATION:
                    responses.add(ExerciseQuestionSubmissionDTO.forTypedAnswer(id,
                            nearMiss ? "من هر روز پانی پیتا ہوں" : TRANSLATION));
                    break;
                case PERSIAN_TYPING:
                    responses.add(partial ? ExerciseQuestionSubmissionDTO.unanswered(id)
                            : ExerciseQuestionSubmissionDTO.forTypedAnswer(id, nearMiss ? "صبح شما بخیرد" : TYPING));
                    break;
                default:
                    throw new AssertionError("Unexpected question type");
            }
        }
        return new ExerciseSubmissionDTO(presentation.getExerciseId(), presentation.getChapterId(), true, responses);
    }

    private static int choice(List<ExerciseChoiceDTO> choices, String text) {
        return choices.stream().filter(choice -> text.equals(choice.getText())).findFirst()
                .orElseThrow(() -> new AssertionError("Missing fixture choice: " + text)).getChoiceId();
    }

    private static UC12QuestionFeedbackDTO feedback(UC12ResultsDTO result, ExerciseTypeEnum type) {
        return result.getQuestionFeedbacks().stream().filter(item -> item.getExerciseType() == type)
                .findFirst().orElseThrow(() -> new AssertionError("Missing feedback for " + type));
    }

    private static RemoteBusinessFacade connect() throws Exception {
        return (RemoteBusinessFacade) LocateRegistry.getRegistry(
                System.getProperty("persian.rmi.host", "127.0.0.1"),
                Integer.getInteger("persian.rmi.registryPort", 1099))
                .lookup(System.getProperty("persian.rmi.serviceName", "PersianLearning"));
    }

    private static void remove(RemoteBusinessFacade server, int chapterId) throws Exception {
        server.deleteChapter(chapterId, true, server.getChapterRevision(chapterId));
    }

    private static String blank() {
        return System.getProperty("wp02.blank", "____");
    }

    private static String uniqueTitle() {
        return ORIGINAL_TITLE + " " + suffix();
    }

    private static String suffix() {
        StringBuilder digits = new StringBuilder();
        for (char digit : Integer.toString(UUID.randomUUID().hashCode() & Integer.MAX_VALUE).toCharArray()) {
            digits.append((char) ('\u06F0' + digit - '0'));
        }
        return digits.toString();
    }
}
