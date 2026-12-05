package edu.persianlearningapp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import edu.persianlearningapp.client.BusinessFacadeRmiClient;
import edu.persianlearningapp.client.RemoteAccessException;
import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.shared.DTO.ComponentType;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

@EnabledIfSystemProperty(named = "wp04.rmi.integration", matches = "true")
@Timeout(60)
class Wp04RmiConcurrencyIntegrationTest {
    private static final int CLIENT_COUNT = 4;
    private static final int QUESTION_COUNT = 3;
    private static final String LESSON_TYPE = ComponentType.LESSON_TEXT.name();
    private static final String CORRECT_OPTION = "آب";
    private static final String INCORRECT_OPTION = "نان";
    private static final List<String> PERSIAN_CONTENT = Arrays.asList(
            "امروز هوا خوب است", "آسمان آبی است", "من کتاب می خوانم", "درخت سبز است");
    private static final List<String> URDU_CONTENT = Arrays.asList(
            "آج موسم اچھا ہے", "آسمان نیلا ہے", "میں کتاب پڑھتا ہوں", "درخت سبز ہے");

    @Test
    void fourClientsCanReadAndSaveContentInIndependentChapters() throws Exception {
        try (TestChapters data = new TestChapters()) {
            for (int index = 0; index < CLIENT_COUNT; index++) {
                data.create(index);
            }

            List<Integer> savedGlossaryIds = runTogether(connectFour(), (client, index) -> {
                int chapter = data.chapterIds.get(index);
                assertTrue(client.listChapters().stream().anyMatch(item -> item.getId() == chapter));
                assertEquals(data.title("فصل آغازین", index), client.getChapter(chapter).getTitle());

                client.renameChapter(chapter, data.title("عنوان ویرایش شده", index));
                client.getStructure(chapter);
                client.saveStructure(chapter, Collections.singletonList(
                        new UC2ChapterComponentDTO(0, chapter, LESSON_TYPE, 1)));
                int component = client.getStructure(chapter).get(0).getId();
                client.saveContent(chapter, component, PERSIAN_CONTENT.get(index), URDU_CONTENT.get(index));
                client.listForAdmin(chapter);
                return client.addEntry(chapter, "آب", data.title("پانی", index));
            });

            for (int index = 0; index < CLIENT_COUNT; index++) {
                int chapter = data.chapterIds.get(index);
                assertEquals(data.title("عنوان ویرایش شده", index), data.admin.getChapter(chapter).getTitle());
                List<UC2ChapterComponentDTO> structure = data.admin.getStructure(chapter);
                assertEquals(1, structure.size());
                UC2ChapterComponentDTO component = structure.get(0);
                assertEquals(chapter, component.getChapterId());
                assertEquals(LESSON_TYPE, component.getComponentType());
                assertEquals(1, component.getDisplayOrder());
                UC3ComponentContentDTO content = data.admin.getContent(chapter, component.getId());
                assertEquals(PERSIAN_CONTENT.get(index), content.getPersianContent());
                assertEquals(URDU_CONTENT.get(index), content.getUrduContent());

                List<UC4GlossaryEntryDTO> glossary = data.admin.listForAdmin(chapter);
                assertEquals(1, glossary.size());
                UC4GlossaryEntryDTO entry = glossary.get(0);
                assertEquals(savedGlossaryIds.get(index).intValue(), entry.getId());
                assertEquals(chapter, entry.getChapterId());
                assertEquals("آب", entry.getPersianWord());
                assertEquals(data.title("پانی", index), entry.getUrduMeaning());
            }
        }
    }

    @Test
    void onlyOneEditFromTheSameChapterRevisionSucceeds() throws Exception {
        try (TestChapters data = new TestChapters()) {
            int chapter = data.create(0);
            List<BusinessFacadeRmiClient> clients = connectFour();
            for (BusinessFacadeRmiClient client : clients) {
                assertEquals(data.title("فصل آغازین", 0), client.getChapter(chapter).getTitle());
            }

            List<Boolean> edits = runTogether(clients, (client, index) -> {
                try {
                    client.renameChapter(chapter, data.title("عنوان پیشنهادی", index));
                    return true;
                } catch (RemoteAccessException failure) {
                    assertEquals(Category.CONFLICT, failure.getCategory(), failure.getMessage());
                    return false;
                }
            });

            assertEquals(1, Collections.frequency(edits, true));
            String winningTitle = data.title("عنوان پیشنهادی", edits.indexOf(true));
            assertEquals(winningTitle, data.admin.getChapter(chapter).getTitle());

            for (BusinessFacadeRmiClient client : clients) {
                assertEquals(winningTitle, client.getChapter(chapter).getTitle());
            }
            String refreshedTitle = data.title("عنوان تازه", 0);
            clients.get(edits.indexOf(false)).renameChapter(chapter, refreshedTitle);
            assertEquals(refreshedTitle, data.admin.getChapter(chapter).getTitle());
        }
    }

    @Test
    void fourLearnersReceiveOnlyTheirOwnAnswersAndScoresForTheSameChapter() throws Exception {
        try (TestChapters data = new TestChapters()) {
            int chapter = data.create(0);
            seedMultipleChoiceExercise(data.admin, chapter);
            List<BusinessFacadeRmiClient> clients = connectFour();
            List<ExercisePresentationDTO> exercises = runTogether(clients,
                    (client, index) -> client.startExercise(chapter));
            assertEquals(CLIENT_COUNT, exercises.stream().map(ExercisePresentationDTO::getExerciseId)
                    .distinct().count());

            List<UC12ResultsDTO> results = runTogether(clients, (client, index) -> {
                ExercisePresentationDTO exercise = exercises.get(index);
                assertEquals(QUESTION_COUNT, exercise.getQuestions().size());
                return client.submitExercise(submission(exercise, index));
            });

            for (int index = 0; index < CLIENT_COUNT; index++) {
                UC12ResultsDTO result = results.get(index);
                assertEquals(chapter, result.getChapterId());
                assertEquals(index, result.getCorrectCount());
                assertEquals(QUESTION_COUNT - index, result.getIncorrectCount());
                assertEquals(0, result.getUnansweredCount());
                assertEquals(index * 100.0 / QUESTION_COUNT, result.getOverallScore(), 0.000001);
                assertEquals(QUESTION_COUNT, result.getQuestionFeedbacks().size());

                for (int position = 0; position < QUESTION_COUNT; position++) {
                    int questionId = exercises.get(index).getQuestions().get(position).getQuestionId();
                    UC12QuestionFeedbackDTO feedback = result.getQuestionFeedbacks().stream()
                            .filter(item -> item.getQuestionId() == questionId).findFirst()
                            .orElseThrow(() -> new AssertionError("Missing feedback for question " + questionId));
                    assertEquals(position < index ? CORRECT_OPTION : INCORRECT_OPTION, feedback.getLearnerAnswer());
                    assertEquals(position < index ? QuestionResultStatusEnum.CORRECT : QuestionResultStatusEnum.INCORRECT,
                            feedback.getStatus());
                }
            }
        }
    }

    private static void seedMultipleChoiceExercise(BusinessFacadeRmiClient admin, int chapter) {
        admin.getExerciseConfiguration(chapter);
        ExerciseConfigurationDTO configuration = new ExerciseConfigurationDTO(chapter);
        configuration.addExerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE);
        admin.saveExerciseConfiguration(configuration);

        for (int position = 0; position < QUESTION_COUNT; position++) {
            admin.listMCQs(chapter);
            UC5MultipleChoiceQuestionDTO question = new UC5MultipleChoiceQuestionDTO.Builder()
                    .chapterId(chapter).prompt("پرسش " + (char) ('۱' + position)).build();
            question.addOption(new UC5AnswerOptionDTO((short) 0, CORRECT_OPTION, (short) 1, true));
            question.addOption(new UC5AnswerOptionDTO((short) 0, INCORRECT_OPTION, (short) 2, false));
            admin.createMCQ(question);
        }
    }

    private static ExerciseSubmissionDTO submission(ExercisePresentationDTO exercise, int correctCount) {
        List<ExerciseQuestionSubmissionDTO> responses = new ArrayList<>();
        for (int position = 0; position < exercise.getQuestions().size(); position++) {
            ExerciseQuestionPresentationDTO question = exercise.getQuestions().get(position);
            String answer = position < correctCount ? CORRECT_OPTION : INCORRECT_OPTION;
            int choiceId = question.getOptions().stream().filter(choice -> answer.equals(choice.getText()))
                    .findFirst().orElseThrow(() -> new AssertionError("Missing exercise choice " + answer))
                    .getChoiceId();
            responses.add(ExerciseQuestionSubmissionDTO.forMultipleChoice(question.getQuestionId(), choiceId));
        }
        return new ExerciseSubmissionDTO(exercise.getExerciseId(), exercise.getChapterId(), true, responses);
    }

    private static BusinessFacadeRmiClient connect() {
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(
                System.getProperty("persian.rmi.host", "127.0.0.1"),
                Integer.getInteger("persian.rmi.registryPort", 1099),
                System.getProperty("persian.rmi.serviceName", "PersianLearning"));
        client.reconnect();
        return client;
    }

    private static List<BusinessFacadeRmiClient> connectFour() {
        List<BusinessFacadeRmiClient> clients = new ArrayList<>();
        for (int index = 0; index < CLIENT_COUNT; index++) {
            clients.add(connect());
        }
        return clients;
    }

    private static <T> List<T> runTogether(List<BusinessFacadeRmiClient> clients,
            BiFunction<BusinessFacadeRmiClient, Integer, T> operation) throws Exception {
        ExecutorService workers = Executors.newFixedThreadPool(clients.size());
        CountDownLatch ready = new CountDownLatch(clients.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> pending = new ArrayList<>();
        try {
            for (int index = 0; index < clients.size(); index++) {
                final int clientIndex = index;
                pending.add(workers.submit(() -> {
                    ready.countDown();
                    start.await();
                    return operation.apply(clients.get(clientIndex), clientIndex);
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "Four client workers did not reach the start gate");
            start.countDown();

            List<T> results = new ArrayList<>();
            for (Future<T> response : pending) {
                results.add(response.get(15, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            workers.shutdownNow();
            workers.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private static final class TestChapters implements AutoCloseable {
        private final BusinessFacadeRmiClient admin = connect();
        private final List<Integer> chapterIds = new ArrayList<>();
        private final String suffix = persianDigits(UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE);

        int create(int index) {
            int chapter = admin.createChapter(title("فصل آغازین", index));
            chapterIds.add(chapter);
            return chapter;
        }

        String title(String description, int index) {
            return description + " " + suffix + " " + persianDigits(index);
        }

        @Override
        public void close() {
            RuntimeException cleanupFailure = null;
            for (int chapter : chapterIds) {
                try {
                    admin.getChapter(chapter);
                    admin.deleteChapter(chapter, true);
                } catch (RuntimeException failure) {
                    if (cleanupFailure == null) {
                        cleanupFailure = failure;
                    } else {
                        cleanupFailure.addSuppressed(failure);
                    }
                }
            }
            if (cleanupFailure != null) {
                throw cleanupFailure;
            }
        }

        private static String persianDigits(long number) {
            StringBuilder digits = new StringBuilder();
            for (char digit : Long.toString(number).toCharArray()) {
                digits.append((char) ('۰' + digit - '0'));
            }
            return digits.toString();
        }
    }
}
