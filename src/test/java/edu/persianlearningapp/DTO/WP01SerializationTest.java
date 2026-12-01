package edu.persianlearningapp.DTO;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.sql.Timestamp;
import java.util.*;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.ExerciseChoiceDTO;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public class WP01SerializationTest {

    private <T> T roundTrip(T value, Class<T> type) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(value);
        }
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            T copy = type.cast(in.readObject());
            assertNotSame(value, copy);
            return copy;
        }
    }

    @Test
    void chapterReadingGraphPreservesUnicodeAndOptionalContent() throws Exception {
        UC1ChapterDTO chapter = new UC1ChapterDTO(1, "فارسی");
        chapter.setCreatedAt(new Timestamp(1700000000000L));
        UC2ChapterComponentDTO component = new UC2ChapterComponentDTO(2, 1, "READING", 1);
        UC3ComponentContentDTO content = new UC3ComponentContentDTO(2, "سلام دنیا", "دنیا کو سلام");
        UC4GlossaryEntryDTO entry = new UC4GlossaryEntryDTO(3, 1, "کتاب", "کتاب");
        chapter.addComponent(component);
        chapter.addGlossaryEntry(entry);
        UC10ChapterReadingDTO original = new UC10ChapterReadingDTO(chapter,
                Arrays.asList(new UC10ChapterReadingDTO.Section(component, content),
                        new UC10ChapterReadingDTO.Section(
                                new UC2ChapterComponentDTO(4, 1, "READING", 2), null)),
                Collections.singletonList(entry));
        UC10ChapterReadingDTO copy = roundTrip(original, UC10ChapterReadingDTO.class);
        assertEquals(1, copy.getChapter().getId());
        assertEquals("فارسی", copy.getChapter().getTitle());
        assertEquals(chapter.getCreatedAt(), copy.getChapter().getCreatedAt());
        assertNull(copy.getChapter().getUpdatedAt());
        assertEquals(2, copy.getChapter().getComponents().get(0).getId());
        assertEquals("کتاب", copy.getChapter().getGlossaryEntries().get(0).getPersianWord());
        assertEquals(2, copy.getSections().size());
        assertEquals("سلام دنیا", copy.getSections().get(0).getContent().getPersianContent());
        assertEquals("دنیا کو سلام", copy.getSections().get(0).getContent().getUrduContent());
        assertNull(copy.getSections().get(1).getContent());
        assertEquals(3, copy.getGlossaryEntries().get(0).getId());
    }

    @Test
    void configurationPreservesAllFiveTypes() throws Exception {
        ExerciseConfigurationDTO config = new ExerciseConfigurationDTO(1);
        for (ExerciseTypeEnum type : ExerciseTypeEnum.values()) {
            config.addExerciseType(type);
        }
        ExerciseConfigurationDTO copy = roundTrip(config, ExerciseConfigurationDTO.class);
        assertEquals(1, copy.getChapterId());
        assertEquals(EnumSet.allOf(ExerciseTypeEnum.class), copy.getSelectedTypes());
    }

    @Test
    void multipleChoiceAuthoringGraph() throws Exception {
        UC5MultipleChoiceQuestionDTO question = new UC5MultipleChoiceQuestionDTO.Builder()
                .questionId(11).chapterId(1).prompt("درست جواب").displayOrder(1).build();
        question.addOption(new UC5AnswerOptionDTO((short) 1, "آب", (short) 1, true));
        question.addOption(new UC5AnswerOptionDTO((short) 2, "نان", (short) 2, false));
        UC5MultipleChoiceQuestionDTO copy = roundTrip(question, UC5MultipleChoiceQuestionDTO.class);
        assertEquals(11, copy.getQuestionId());
        assertEquals(1, copy.getChapterId());
        assertEquals(1, copy.getDisplayOrder());
        assertEquals(ExerciseTypeEnum.MULTIPLE_CHOICE, copy.getExerciseType());
        assertEquals("درست جواب", copy.getPrompt());
        assertEquals(2, copy.getOptions().size());
        assertTrue(copy.getOptions().get(0).isCorrect());
        assertFalse(copy.getOptions().get(1).isCorrect());
        assertEquals("آب", copy.getOptions().get(0).getOptionText());
    }

    @Test
    void matchingAuthoringGraph() throws Exception {
        UC6VocabularyMatchingQuestionDTO question = new UC6VocabularyMatchingQuestionDTO(12, 1, "ملائیں", 2);
        question.addPair(new UC6MatchingPairDTO(21, "آب", "پانی", 1));
        question.addPair(new UC6MatchingPairDTO(22, "نان", "روٹی", 2));
        UC6VocabularyMatchingQuestionDTO copy = roundTrip(question, UC6VocabularyMatchingQuestionDTO.class);
        assertEquals(2, copy.getPairs().size());
        assertEquals(21, copy.getPairs().get(0).getPairId());
        assertEquals("آب", copy.getPairs().get(0).getLeftText());
        assertEquals("پانی", copy.getPairs().get(0).getRightText());
        assertEquals(2, copy.getPairs().get(1).getDisplayOrder());
    }

    @Test
    void sentenceCompletionAndTranslationAlternatives() throws Exception {
        UC7SentenceCompletionQuestionDTO sentence = new UC7SentenceCompletionQuestionDTO(13, 1, "من ...", "هستم", 3);
        sentence.addAlternative(new UC7UC8AcceptedAlternative(31, 13, "باشم", 1));
        UC7SentenceCompletionQuestionDTO s = roundTrip(sentence, UC7SentenceCompletionQuestionDTO.class);
        assertEquals("هستم", s.getModelCompletion());
        assertEquals("باشم", s.getAlternatives().get(0).getAnswerText());
        UC8TranslationQuestionDTO translation = new UC8TranslationQuestionDTO(14, 1, "سلام", "آداب", 4);
        translation.addAlternative(new UC7UC8AcceptedAlternative(32, 14, "سلام", 1));
        UC8TranslationQuestionDTO t = roundTrip(translation, UC8TranslationQuestionDTO.class);
        assertEquals("سلام", t.getSourceText());
        assertEquals("آداب", t.getModelTranslation());
        assertEquals(14, t.getAlternatives().get(0).getQuestionId());
        assertEquals("سلام", t.getAlternatives().get(0).getAnswerText());
    }

    @Test
    void persianTypingAlternativesAndEmptyCollection() throws Exception {
        UC9PersianTypingQuestionDTO question = new UC9PersianTypingQuestionDTO(15, 1, "بنویسید", "سلام", 5);
        assertTrue(roundTrip(question, UC9PersianTypingQuestionDTO.class).getAlternatives().isEmpty());
        question.setAlternatives(Collections.singletonList(new UC9AcceptedAlternativeDTO(41, 15, "درود", 1)));
        UC9PersianTypingQuestionDTO copy = roundTrip(question, UC9PersianTypingQuestionDTO.class);
        assertEquals("سلام", copy.getModelAnswer());
        assertEquals(41, copy.getAlternatives().get(0).getAlternativeId());
        assertEquals("درود", copy.getAlternatives().get(0).getAnswerText());
    }

    @Test
    void existingResponseVariants() throws Exception {
        assertEquals(Integer.valueOf(2), roundTrip(ExerciseResponseDTO.forMultipleChoice(2),
                ExerciseResponseDTO.class).getSelectedOptionId());
        ExerciseResponseDTO matching = roundTrip(ExerciseResponseDTO.forMatching(Collections.singletonList(
                new ExerciseResponseDTO.MatchingPair("آب", "پانی"))), ExerciseResponseDTO.class);
        assertEquals("آب", matching.getMatchingPairs().get(0).getLeftText());
        assertEquals("پانی", matching.getMatchingPairs().get(0).getRightText());
        assertEquals("سلام", roundTrip(ExerciseResponseDTO.forTypedAnswer("سلام"), ExerciseResponseDTO.class).getTypedAnswer());
        ExerciseResponseDTO blank = roundTrip(ExerciseResponseDTO.unanswered(), ExerciseResponseDTO.class);
        assertNull(blank.getSelectedOptionId());
        assertNull(blank.getTypedAnswer());
        assertTrue(blank.getMatchingPairs().isEmpty());
    }

    @Test
    void exercisePresentationGraph() throws Exception {
        List<ExerciseChoiceDTO> choices = Arrays.asList(new ExerciseChoiceDTO(1, "آب"), new ExerciseChoiceDTO(2, "نان"));
        List<ExerciseQuestionPresentationDTO> questions = new ArrayList<>();
        questions.add(ExerciseQuestionPresentationDTO.forMultipleChoice(11, 1, "منتخب کریں", 1, choices));
        questions.add(ExerciseQuestionPresentationDTO.forMatching(12, 1, "ملائیں", 2, choices,
                Arrays.asList(new ExerciseChoiceDTO(3, "روٹی"), new ExerciseChoiceDTO(4, "پانی"))));
        questions.add(ExerciseQuestionPresentationDTO.forTypedAnswer(13, 1, ExerciseTypeEnum.SENTENCE_COMPLETION, "من ...", 3));
        questions.add(ExerciseQuestionPresentationDTO.forTypedAnswer(14, 1, ExerciseTypeEnum.TRANSLATION, "سلام", 4));
        questions.add(ExerciseQuestionPresentationDTO.forTypedAnswer(15, 1, ExerciseTypeEnum.PERSIAN_TYPING, "بنویسید", 5));
        ExercisePresentationDTO copy = roundTrip(new ExercisePresentationDTO("exercise-1", 1, "فارسی", questions), ExercisePresentationDTO.class);
        assertEquals("exercise-1", copy.getExerciseId());
        assertEquals("فارسی", copy.getChapterTitle());
        assertEquals(1, copy.getChapterId());
        assertEquals(5, copy.getQuestions().size());
        for (int i = 0; i < 5; i++) {
            assertEquals(questions.get(i).getExerciseType(), copy.getQuestions().get(i).getExerciseType());
            assertEquals(i + 1, copy.getQuestions().get(i).getDisplayOrder());
        }
        assertEquals("آب", copy.getQuestions().get(0).getOptions().get(0).getText());
        assertEquals(4, copy.getQuestions().get(1).getRightChoices().get(1).getChoiceId());
        assertTrue(copy.getQuestions().get(4).getOptions().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> copy.getQuestions().clear());
    }

    @Test
    void confirmedSubmissionGraph() throws Exception {
        List<ExerciseQuestionSubmissionDTO> responses = Arrays.asList(
                ExerciseQuestionSubmissionDTO.forMultipleChoice(11, 2),
                ExerciseQuestionSubmissionDTO.forMatching(12, Collections.singletonList(
                        new ExerciseQuestionSubmissionDTO.MatchingPair(1, 4))),
                ExerciseQuestionSubmissionDTO.forTypedAnswer(13, "هستم"),
                ExerciseQuestionSubmissionDTO.forTypedAnswer(14, ""),
                ExerciseQuestionSubmissionDTO.unanswered(15));
        ExerciseSubmissionDTO copy = roundTrip(new ExerciseSubmissionDTO("exercise-1", 1, true, responses), ExerciseSubmissionDTO.class);
        assertEquals("exercise-1", copy.getExerciseId());
        assertEquals(1, copy.getChapterId());
        assertTrue(copy.isConfirmed());
        assertEquals(5, copy.getResponses().size());
        assertEquals(Integer.valueOf(2), copy.getResponses().get(0).getSelectedOptionId());
        assertEquals(1, copy.getResponses().get(1).getMatchingPairs().get(0).getLeftChoiceId());
        assertEquals(4, copy.getResponses().get(1).getMatchingPairs().get(0).getRightChoiceId());
        assertEquals("هستم", copy.getResponses().get(2).getTypedAnswer());
        assertEquals("", copy.getResponses().get(3).getTypedAnswer());
        assertNull(copy.getResponses().get(4).getTypedAnswer());
        assertNull(copy.getResponses().get(4).getSelectedOptionId());
        assertFalse(roundTrip(new ExerciseSubmissionDTO("exercise-1", 1, false, responses), ExerciseSubmissionDTO.class).isConfirmed());
        assertThrows(UnsupportedOperationException.class, () -> copy.getResponses().clear());
    }

    @Test
    void evaluationAndCorrectiveFeedbackGraphs() throws Exception {
        QuestionResultDTO question = new QuestionResultDTO(15, ExerciseTypeEnum.PERSIAN_TYPING,
                "بنویسید", "سلام", "سلام", 100.0, QuestionResultStatusEnum.SIMILARITY);
        ExerciseResultDTO result = roundTrip(new ExerciseResultDTO(1, 100.0, Collections.singletonList(question)), ExerciseResultDTO.class);
        assertEquals(100.0, result.getOverallScore(), 0.0);
        assertEquals("سلام", result.getQuestionResults().get(0).getModelAnswer());
        UC12QuestionFeedbackDTO feedback = UC12QuestionFeedbackDTO.builder().questionId(15)
                .exerciseType(ExerciseTypeEnum.PERSIAN_TYPING).prompt("بنویسید")
                .learnerAnswer("سلام").modelAnswer("سلام").score(100.0)
                .status(QuestionResultStatusEnum.SIMILARITY)
                .similarityType(UC12SimilarityTypeEnum.LEVENSHTEIN).similarityLabel("حروف کی مماثلت").build();
        UC12ResultsDTO copy = roundTrip(UC12ResultsDTO.builder().chapterId(1).overallScore(100.0)
                .questionFeedbacks(Collections.singletonList(feedback)).correctCount(0)
                .incorrectCount(0).unansweredCount(0).build(), UC12ResultsDTO.class);
        assertEquals(100.0, copy.getOverallScore(), 0.0);
        UC12QuestionFeedbackDTO f = copy.getQuestionFeedbacks().get(0);
        assertEquals(QuestionResultStatusEnum.SIMILARITY, f.getStatus());
        assertEquals(UC12SimilarityTypeEnum.LEVENSHTEIN, f.getSimilarityType());
        assertEquals("حروف کی مماثلت", f.getSimilarityLabel());
        assertEquals("سلام", f.getLearnerAnswer());
        assertEquals("سلام", f.getModelAnswer());
    }

    @Test
    void remoteFailuresPreserveSafeDataOnly() throws Exception {
        for (RemoteFailureTypeEnum type : RemoteFailureTypeEnum.values()) {
            RemoteBusinessException copy = roundTrip(new RemoteBusinessException(type, "درخواست ناکام"), RemoteBusinessException.class);
            assertEquals(type, copy.getFailureType());
            assertEquals("درخواست ناکام", copy.getMessage());
            assertNull(copy.getCause());
            assertEquals(0, copy.getStackTrace().length);
            assertEquals(0, copy.getSuppressed().length);
        }
    }

    @Test
    void contractVersionCompatibility() {
        assertTrue(ContractVersion.isCompatible(ContractVersion.CURRENT));
        assertFalse(ContractVersion.isCompatible("incompatible-version"));
        assertFalse(ContractVersion.isCompatible(null));
        assertFalse(ContractVersion.isCompatible(""));
    }

    @Test
    void everyTransferredDtoDeclaresExplicitSerialVersionUid() throws Exception {
        Class<?>[] types = {UC1ChapterDTO.class, UC2ChapterComponentDTO.class,
                UC3ComponentContentDTO.class, UC4GlossaryEntryDTO.class, UC10ChapterReadingDTO.class,
                UC10ChapterReadingDTO.Section.class, ExerciseConfigurationDTO.class, ExerciseQuestionDTO.class,
                UC5AnswerOptionDTO.class, UC5MultipleChoiceQuestionDTO.class, UC6MatchingPairDTO.class,
                UC6VocabularyMatchingQuestionDTO.class, UC7SentenceCompletionQuestionDTO.class,
                UC7UC8AcceptedAlternative.class, UC8TranslationQuestionDTO.class, UC9AcceptedAlternativeDTO.class,
                UC9PersianTypingQuestionDTO.class, ExerciseResponseDTO.class, ExerciseResponseDTO.MatchingPair.class,
                ExerciseResultDTO.class, QuestionResultDTO.class, UC12QuestionFeedbackDTO.class, UC12ResultsDTO.class,
                ExerciseChoiceDTO.class, ExerciseQuestionPresentationDTO.class, ExercisePresentationDTO.class,
                ExerciseQuestionSubmissionDTO.class, ExerciseQuestionSubmissionDTO.MatchingPair.class,
                ExerciseSubmissionDTO.class, RemoteBusinessException.class};
        for (Class<?> type : types) {
            assertTrue(Serializable.class.isAssignableFrom(type), type.getName());
            java.lang.reflect.Field uid = type.getDeclaredField("serialVersionUID");
            assertEquals(long.class, uid.getType());
            assertTrue(java.lang.reflect.Modifier.isStatic(uid.getModifiers()));
            assertTrue(java.lang.reflect.Modifier.isFinal(uid.getModifiers()));
            assertEquals(1L, ObjectStreamClass.lookup(type).getSerialVersionUID());
        }
    }
}
