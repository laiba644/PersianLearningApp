package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.*;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.DTO.*;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.DTO.ExerciseChoiceDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public class WP01ContractTest {

    private final IExerciseDTOMapper mapper = new ExerciseDTOMapper();
    private static final int CHAPTER = 9;
    private static final String EXERCISE = "attempt-1";

    private List<ExerciseQuestionDTO> source() {
        UC5MultipleChoiceQuestionDTO mcq = new UC5MultipleChoiceQuestionDTO.Builder()
                .questionId(1).chapterId(CHAPTER).prompt("انتخاب کنید")
                .displayOrder(1).build();
        mcq.addOption(new UC5AnswerOptionDTO((short) 12, "نان", (short) 2, false));
        mcq.addOption(new UC5AnswerOptionDTO((short) 11, "آب", (short) 1, true));

        UC6VocabularyMatchingQuestionDTO matching =
                new UC6VocabularyMatchingQuestionDTO(2, CHAPTER, "مطابقت", 2);
        matching.addPair(new UC6MatchingPairDTO(101, "کتاب", "book", 1));
        matching.addPair(new UC6MatchingPairDTO(102, "آب", "water", 2));

        UC7SentenceCompletionQuestionDTO sentence = new UC7SentenceCompletionQuestionDTO(
                3, CHAPTER, "من ...", "secretSentenceModel", 3);
        sentence.addAlternative(new UC7UC8AcceptedAlternative(31, 3, "secretSentenceAlternative", 1));
        UC8TranslationQuestionDTO translation = new UC8TranslationQuestionDTO(
                4, CHAPTER, "ترجمه", "secretTranslationModel", 4);
        translation.addAlternative(new UC7UC8AcceptedAlternative(41, 4, "secretTranslationAlternative", 1));
        UC9PersianTypingQuestionDTO typing = new UC9PersianTypingQuestionDTO(
                5, CHAPTER, "بنویسید", "secretTypingModel", 5);
        typing.setAlternatives(Collections.singletonList(
                new UC9AcceptedAlternativeDTO(51, 5, "secretTypingAlternative", 1)));
        return Arrays.asList(typing, matching, mcq, translation, sentence);
    }

    private ExercisePresentationDTO presentation() {
        return mapper.toPresentation(EXERCISE, CHAPTER, "درس", source());
    }

    private int choiceId(List<ExerciseChoiceDTO> choices, String text) {
        return choices.stream().filter(c -> text.equals(c.getText()))
                .findFirst().get().getChoiceId();
    }

    private List<ExerciseQuestionSubmissionDTO> validResponses(ExercisePresentationDTO p) {
        ExerciseQuestionPresentationDTO matching = p.getQuestions().get(1);
        int left = choiceId(matching.getLeftChoices(), "کتاب");
        int right = choiceId(matching.getRightChoices(), "book");
        return new ArrayList<>(Arrays.asList(
                ExerciseQuestionSubmissionDTO.forTypedAnswer(5, "سلام"),
                ExerciseQuestionSubmissionDTO.forMultipleChoice(1, 11),
                ExerciseQuestionSubmissionDTO.forMatching(2, Collections.singletonList(
                        new ExerciseQuestionSubmissionDTO.MatchingPair(left, right))),
                ExerciseQuestionSubmissionDTO.unanswered(3),
                ExerciseQuestionSubmissionDTO.forTypedAnswer(4, "درست")));
    }

    private ExerciseSubmissionDTO submission(List<ExerciseQuestionSubmissionDTO> responses) {
        return new ExerciseSubmissionDTO(EXERCISE, CHAPTER, true, responses);
    }

    private void rejectReplacement(int index, ExerciseQuestionSubmissionDTO replacement) {
        ExercisePresentationDTO p = presentation();
        List<ExerciseQuestionSubmissionDTO> responses = validResponses(p);
        responses.set(index, replacement);
        assertThrows(BusinessException.class, () -> mapper.toResponses(p, submission(responses)));
    }

    @Test
    void presentationContainsAllTypesInSavedOrder() {
        ExercisePresentationDTO p = presentation();
        assertEquals(EXERCISE, p.getExerciseId());
        assertEquals(CHAPTER, p.getChapterId());
        assertEquals("درس", p.getChapterTitle());
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), p.getQuestions().stream()
                .map(ExerciseQuestionPresentationDTO::getQuestionId).collect(Collectors.toList()));
        assertEquals(EnumSet.allOf(ExerciseTypeEnum.class), p.getQuestions().stream()
                .map(ExerciseQuestionPresentationDTO::getExerciseType).collect(Collectors.toSet()));
        assertEquals(Arrays.asList(11, 12), p.getQuestions().get(0).getOptions().stream()
                .map(ExerciseChoiceDTO::getChoiceId).collect(Collectors.toList()));
        for (int i = 2; i < 5; i++) {
            ExerciseQuestionPresentationDTO q = p.getQuestions().get(i);
            assertTrue(q.getOptions().isEmpty());
            assertTrue(q.getLeftChoices().isEmpty());
            assertTrue(q.getRightChoices().isEmpty());
        }
    }

    @Test
    void presentationSerializationDoesNotContainModelOrAlternativeAnswers() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(presentation());
        }
        String serialized = new String(bytes.toByteArray(), StandardCharsets.ISO_8859_1);
        for (String secret : Arrays.asList("secretSentenceModel", "secretSentenceAlternative",
                "secretTranslationModel", "secretTranslationAlternative", "secretTypingModel",
                "secretTypingAlternative")) {
            assertFalse(serialized.contains(secret));
        }
    }

    private void assertFields(Class<?> type, String... expected) {
        Set<String> actual = Arrays.stream(type.getDeclaredFields())
                .filter(f -> !Modifier.isStatic(f.getModifiers()))
                .map(Field::getName).collect(Collectors.toSet());
        assertEquals(new HashSet<>(Arrays.asList(expected)), actual);
    }

    @Test
    void learnerPresentationHasOnlyAnswerSafeFields() {
        assertFields(ExercisePresentationDTO.class, "exerciseId", "chapterId", "chapterTitle", "questions");
        assertFields(ExerciseQuestionPresentationDTO.class, "questionId", "chapterId", "exerciseType",
                "prompt", "displayOrder", "options", "leftChoices", "rightChoices");
        assertFields(ExerciseChoiceDTO.class, "choiceId", "text");
        assertEquals(Object.class, ExerciseQuestionPresentationDTO.class.getSuperclass());
        assertEquals(Object.class, ExerciseChoiceDTO.class.getSuperclass());
    }

    @Test
    void submissionHasNoClientScoresOrAnswerFlags() {
        assertFields(ExerciseSubmissionDTO.class, "exerciseId", "chapterId", "confirmed", "responses");
        assertFields(ExerciseQuestionSubmissionDTO.class, "questionId", "selectedOptionId", "matchingPairs", "typedAnswer");
        assertFields(ExerciseQuestionSubmissionDTO.MatchingPair.class, "leftChoiceId", "rightChoiceId");
    }

    @Test
    void matchingChoicesUseDistinctIdsWithoutSourcePairIds() {
        ExerciseQuestionPresentationDTO matching = presentation().getQuestions().get(1);
        Set<Integer> ids = new HashSet<>();
        for (ExerciseChoiceDTO c : matching.getLeftChoices()) {
            assertTrue(ids.add(c.getChoiceId()));
        }
        for (ExerciseChoiceDTO c : matching.getRightChoices()) {
            assertTrue(ids.add(c.getChoiceId()));
        }
        assertEquals(4, ids.size());
        assertFalse(ids.contains(101));
        assertFalse(ids.contains(102));
        assertEquals(new HashSet<>(Arrays.asList("book", "water")), matching.getRightChoices()
                .stream().map(ExerciseChoiceDTO::getText).collect(Collectors.toSet()));
        assertTrue(matching.getOptions().isEmpty());
    }

    @Test
    void validMixedSubmissionMapsToExistingResponsesInSavedOrder() {
        ExercisePresentationDTO p = presentation();
        Map<Integer, ExerciseResponseDTO> mapped = mapper.toResponses(p, submission(validResponses(p)));
        assertEquals(Arrays.asList(1, 2, 3, 4, 5), new ArrayList<>(mapped.keySet()));
        assertEquals(Integer.valueOf(11), mapped.get(1).getSelectedOptionId());
        assertEquals("کتاب", mapped.get(2).getMatchingPairs().get(0).getLeftText());
        assertEquals("book", mapped.get(2).getMatchingPairs().get(0).getRightText());
        assertNull(mapped.get(3).getTypedAnswer());
        assertEquals("درست", mapped.get(4).getTypedAnswer());
        assertEquals("سلام", mapped.get(5).getTypedAnswer());
        assertThrows(UnsupportedOperationException.class, () -> mapped.clear());
    }

    @Test
    void incorrectButValidResponsesAreMappedForServerEvaluation() {
        ExercisePresentationDTO p = presentation();
        ExerciseQuestionPresentationDTO matching = p.getQuestions().get(1);
        List<ExerciseQuestionSubmissionDTO> responses = validResponses(p);
        responses.set(1, ExerciseQuestionSubmissionDTO.forMultipleChoice(1, 12));
        responses.set(2, ExerciseQuestionSubmissionDTO.forMatching(2, Collections.singletonList(
                new ExerciseQuestionSubmissionDTO.MatchingPair(
                        choiceId(matching.getLeftChoices(), "کتاب"),
                        choiceId(matching.getRightChoices(), "water")))));
        Map<Integer, ExerciseResponseDTO> mapped = mapper.toResponses(p, submission(responses));
        assertEquals(Integer.valueOf(12), mapped.get(1).getSelectedOptionId());
        assertEquals("water", mapped.get(2).getMatchingPairs().get(0).getRightText());
    }

    @Test
    void explicitUnansweredResponsesAreAcceptedForEveryQuestionType() {
        ExercisePresentationDTO p = presentation();
        List<ExerciseQuestionSubmissionDTO> responses = p.getQuestions().stream()
                .map(q -> ExerciseQuestionSubmissionDTO.unanswered(q.getQuestionId()))
                .collect(Collectors.toList());
        Map<Integer, ExerciseResponseDTO> mapped = mapper.toResponses(p, submission(responses));
        assertEquals(5, mapped.size());
        for (ExerciseResponseDTO r : mapped.values()) {
            assertNull(r.getSelectedOptionId());
            assertNull(r.getTypedAnswer());
            assertTrue(r.getMatchingPairs().isEmpty());
        }
    }

    @Test
    void unconfirmedWrongExerciseAndWrongChapterAreRejected() {
        ExercisePresentationDTO p = presentation();
        List<ExerciseQuestionSubmissionDTO> responses = validResponses(p);
        assertThrows(BusinessException.class, () -> mapper.toResponses(p,
                new ExerciseSubmissionDTO(EXERCISE, CHAPTER, false, responses)));
        assertThrows(BusinessException.class, () -> mapper.toResponses(p,
                new ExerciseSubmissionDTO("another-attempt", CHAPTER, true, responses)));
        assertThrows(BusinessException.class, () -> mapper.toResponses(p,
                new ExerciseSubmissionDTO(EXERCISE, CHAPTER + 1, true, responses)));
    }

    @Test
    void unknownDuplicateAndMissingQuestionIdsAreRejected() {
        rejectReplacement(0, ExerciseQuestionSubmissionDTO.unanswered(999));
        rejectReplacement(0, ExerciseQuestionSubmissionDTO.unanswered(1));
        ExercisePresentationDTO p = presentation();
        List<ExerciseQuestionSubmissionDTO> responses = validResponses(p);
        responses.remove(0);
        assertThrows(BusinessException.class, () -> mapper.toResponses(p, submission(responses)));
    }

    @Test
    void unknownOptionsAndWrongResponseTypesAreRejected() {
        rejectReplacement(1, ExerciseQuestionSubmissionDTO.forMultipleChoice(1, 999));
        rejectReplacement(1, ExerciseQuestionSubmissionDTO.forTypedAnswer(1, "سلام"));
        rejectReplacement(3, ExerciseQuestionSubmissionDTO.forMultipleChoice(3, 11));
        rejectReplacement(0, ExerciseQuestionSubmissionDTO.forTypedAnswer(5, "English"));
    }

    @Test
    void unknownAndDuplicateMatchingIdsAreRejected() {
        ExercisePresentationDTO p = presentation();
        ExerciseQuestionPresentationDTO q = p.getQuestions().get(1);
        int left1 = q.getLeftChoices().get(0).getChoiceId();
        int left2 = q.getLeftChoices().get(1).getChoiceId();
        int right1 = q.getRightChoices().get(0).getChoiceId();
        int right2 = q.getRightChoices().get(1).getChoiceId();
        List<List<ExerciseQuestionSubmissionDTO.MatchingPair>> invalid = Arrays.asList(
                Collections.singletonList(new ExerciseQuestionSubmissionDTO.MatchingPair(999, right1)),
                Collections.singletonList(new ExerciseQuestionSubmissionDTO.MatchingPair(left1, 999)),
                Arrays.asList(new ExerciseQuestionSubmissionDTO.MatchingPair(left1, right1),
                        new ExerciseQuestionSubmissionDTO.MatchingPair(left1, right2)),
                Arrays.asList(new ExerciseQuestionSubmissionDTO.MatchingPair(left1, right1),
                        new ExerciseQuestionSubmissionDTO.MatchingPair(left2, right1)));
        for (List<ExerciseQuestionSubmissionDTO.MatchingPair> pairs : invalid) {
            List<ExerciseQuestionSubmissionDTO> responses = validResponses(p);
            responses.set(2, ExerciseQuestionSubmissionDTO.forMatching(2, pairs));
            assertThrows(BusinessException.class, () -> mapper.toResponses(p, submission(responses)));
        }
    }

    @Test
    void invalidPresentationSourceIsRejected() {
        List<ExerciseQuestionDTO> questions = source();
        assertThrows(BusinessException.class, () -> mapper.toPresentation(EXERCISE, CHAPTER + 1, "درس", questions));
        assertThrows(BusinessException.class, () -> mapper.toPresentation(EXERCISE, CHAPTER, "درس", Collections.emptyList()));
        List<ExerciseQuestionDTO> duplicates = new ArrayList<>(questions);
        duplicates.add(questions.get(0));
        assertThrows(BusinessException.class, () -> mapper.toPresentation(EXERCISE, CHAPTER, "درس", duplicates));
    }

    private void assertContractType(Type type) {
        if (type instanceof ParameterizedType) {
            ParameterizedType generic = (ParameterizedType) type;
            assertEquals(List.class, generic.getRawType());
            for (Type item : generic.getActualTypeArguments()) {
                assertContractType(item);
            }
            return;
        }
        assertTrue(type instanceof Class<?>);
        Class<?> c = (Class<?>) type;
        if (c.isPrimitive() || c == String.class || c == Integer.class) {
            return;
        }
        assertEquals("edu.persianlearningapp.shared.DTO", c.getPackage().getName());
        assertTrue(Serializable.class.isAssignableFrom(c));
    }

    @Test
    void allRemoteMethodsDeclareTransportExceptionAndUseContractTypes() {
        assertTrue(RemoteBusinessFacade.class.isInterface());
        assertTrue(Remote.class.isAssignableFrom(RemoteBusinessFacade.class));
        assertFalse(IBusinessFacade.class.isAssignableFrom(RemoteBusinessFacade.class));
        Method[] methods = RemoteBusinessFacade.class.getDeclaredMethods();
        assertTrue(methods.length > 0);
        for (Method m : methods) {
            List<Class<?>> exceptions = Arrays.asList(m.getExceptionTypes());
            assertTrue(exceptions.contains(RemoteException.class), m.getName());
            if (!m.getName().equals("getContractVersion")) {
                assertTrue(exceptions.contains(RemoteBusinessException.class), m.getName());
            }
            assertContractType(m.getGenericReturnType());
            for (Type parameter : m.getGenericParameterTypes()) {
                assertContractType(parameter);
            }
        }
    }

    @Test
    void learnerRemoteSignaturesUseSafePresentationAndFeedback() throws Exception {
        Class<?> remote = RemoteBusinessFacade.class;
        assertEquals(ExercisePresentationDTO.class, remote.getMethod("startExercise", int.class).getReturnType());
        assertEquals(UC12ResultsDTO.class, remote.getMethod("submitExercise", ExerciseSubmissionDTO.class).getReturnType());
        assertEquals(String.class, remote.getMethod("getContractVersion").getReturnType());
        assertEquals(String.class, remote.getMethod("getChapterRevision", int.class).getReturnType());
    }
}
