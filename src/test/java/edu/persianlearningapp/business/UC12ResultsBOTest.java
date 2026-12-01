package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;

class UC12ResultsBOTest {

    private final IUC12ResultsBO resultsBO = new UC12ResultsBO();

    @Test
    void preparesSummaryCountsScoresAnswersAndSimilarityLabels() {
        QuestionResultDTO mcqCorrect = new QuestionResultDTO(
                1, ExerciseTypeEnum.MULTIPLE_CHOICE,
                "کتاب کا معنی کیا ہے؟", "کتاب", "کتاب",
                100.0, QuestionResultStatusEnum.CORRECT);

        QuestionResultDTO matchingIncorrect = new QuestionResultDTO(
                2, ExerciseTypeEnum.VOCABULARY_MATCHING,
                "الفاظ ملائیں", "آب — آگ", "آب — پانی",
                0.0, QuestionResultStatusEnum.INCORRECT);

        QuestionResultDTO completionUnanswered = new QuestionResultDTO(
                3, ExerciseTypeEnum.SENTENCE_COMPLETION,
                "من ___ می روم", "", "مدرسہ",
                0.0, QuestionResultStatusEnum.UNANSWERED);

        QuestionResultDTO translationBleu = new QuestionResultDTO(
                4, ExerciseTypeEnum.TRANSLATION,
                "این کتاب خوب است", "یہ کتاب اچھی ہے", "یہ اچھی کتاب ہے",
                72.45, QuestionResultStatusEnum.SIMILARITY);

        QuestionResultDTO typingLevenshtein = new QuestionResultDTO(
                5, ExerciseTypeEnum.PERSIAN_TYPING,
                "قلم لکھیں", "قلم", "قلم",
                100.0, QuestionResultStatusEnum.SIMILARITY);

        ExerciseResultDTO rawResult = new ExerciseResultDTO(
                4,
                54.49,
                Arrays.asList(mcqCorrect, matchingIncorrect, completionUnanswered,
                        translationBleu, typingLevenshtein));

        UC12ResultsDTO prepared = resultsBO.prepareResults(rawResult);

        assertEquals(4, prepared.getChapterId());
        assertEquals(54.49, prepared.getOverallScore(), 0.0001);
        assertEquals(5, prepared.getQuestionFeedbacks().size());
        assertEquals(1, prepared.getCorrectCount());
        assertEquals(1, prepared.getIncorrectCount());
        assertEquals(1, prepared.getUnansweredCount());

        UC12QuestionFeedbackDTO fb1 = prepared.getQuestionFeedbacks().get(0);
        assertEquals(UC12SimilarityTypeEnum.NONE, fb1.getSimilarityType());
        assertEquals("", fb1.getSimilarityLabel());
        assertEquals("کتاب", fb1.getLearnerAnswer());
        assertEquals("کتاب", fb1.getModelAnswer());

        UC12QuestionFeedbackDTO fb3 = prepared.getQuestionFeedbacks().get(2);
        assertEquals(QuestionResultStatusEnum.UNANSWERED, fb3.getStatus());
        assertEquals("", fb3.getLearnerAnswer());
        assertEquals("مدرسہ", fb3.getModelAnswer());

        UC12QuestionFeedbackDTO fb4 = prepared.getQuestionFeedbacks().get(3);
        assertEquals(UC12SimilarityTypeEnum.BLEU, fb4.getSimilarityType());
        assertTrue(fb4.getSimilarityLabel().contains("BLEU"));
        assertTrue(fb4.getSimilarityLabel().contains("مشابہت"));
        assertEquals(72.45, fb4.getScore(), 0.0001);

        UC12QuestionFeedbackDTO fb5 = prepared.getQuestionFeedbacks().get(4);
        assertEquals(UC12SimilarityTypeEnum.LEVENSHTEIN, fb5.getSimilarityType());
        assertTrue(fb5.getSimilarityLabel().contains("Levenshtein"));
        assertTrue(fb5.getSimilarityLabel().contains("مشابہت"));
    }

    @Test
    void unansweredSimilarityQuestionIsCountedAsUnansweredWithEmptySimilarityLabel() {
        QuestionResultDTO unansweredTyping = new QuestionResultDTO(
                9, ExerciseTypeEnum.PERSIAN_TYPING,
                "نام چیست؟", "", "نام",
                0.0, QuestionResultStatusEnum.UNANSWERED);

        ExerciseResultDTO rawResult = new ExerciseResultDTO(
                1, 0.0, Collections.singletonList(unansweredTyping));

        UC12ResultsDTO prepared = resultsBO.prepareResults(rawResult);
        assertEquals(0, prepared.getIncorrectCount());
        assertEquals(1, prepared.getUnansweredCount());
        assertEquals(UC12SimilarityTypeEnum.LEVENSHTEIN,
                prepared.getQuestionFeedbacks().get(0).getSimilarityType());
        assertEquals("", prepared.getQuestionFeedbacks().get(0).getSimilarityLabel());
    }

    @Test
    void throwsBusinessExceptionWhenResultIsNullOrEmpty() {
        assertThrows(BusinessException.class, () -> resultsBO.prepareResults(null));
        assertThrows(BusinessException.class,
                () -> resultsBO.prepareResults(new ExerciseResultDTO(1, 0.0, Collections.emptyList())));
    }
}
