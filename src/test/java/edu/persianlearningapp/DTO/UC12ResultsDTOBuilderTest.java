package edu.persianlearningapp.DTO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;

class UC12ResultsDTOBuilderTest {

    @Test
    void buildsValidQuestionFeedbackAndResultsDTO() {
        UC12QuestionFeedbackDTO correctFeedback = UC12QuestionFeedbackDTO.builder()
                .questionId(1)
                .exerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE)
                .prompt("پہلا سوال")
                .learnerAnswer("کتاب")
                .modelAnswer("کتاب")
                .score(100.0)
                .status(QuestionResultStatusEnum.CORRECT)
                .similarityType(UC12SimilarityTypeEnum.NONE)
                .similarityLabel("")
                .build();

        UC12QuestionFeedbackDTO bleuFeedback = UC12QuestionFeedbackDTO.builder()
                .questionId(2)
                .exerciseType(ExerciseTypeEnum.TRANSLATION)
                .prompt("سلام")
                .learnerAnswer("ہیلو")
                .modelAnswer("سلام")
                .score(75.5)
                .status(QuestionResultStatusEnum.SIMILARITY)
                .similarityType(UC12SimilarityTypeEnum.BLEU)
                .similarityLabel("مشابہت پر مبنی اسکور (BLEU — متنی مشابہت)")
                .build();

        UC12ResultsDTO results = UC12ResultsDTO.builder()
                .chapterId(3)
                .overallScore(87.75)
                .questionFeedbacks(Arrays.asList(correctFeedback, bleuFeedback))
                .correctCount(1)
                .incorrectCount(0)
                .unansweredCount(0)
                .build();

        assertEquals(3, results.getChapterId());
        assertEquals(87.75, results.getOverallScore(), 0.0001);
        assertEquals(2, results.getQuestionFeedbacks().size());
        assertEquals(1, results.getCorrectCount());
        assertEquals(0, results.getIncorrectCount());
        assertEquals(0, results.getUnansweredCount());
        assertEquals(UC12SimilarityTypeEnum.BLEU, results.getQuestionFeedbacks().get(1).getSimilarityType());

        assertThrows(UnsupportedOperationException.class,
                () -> results.getQuestionFeedbacks().add(correctFeedback));
    }

    @Test
    void rejectsOutOfRangeScoresInQuestionFeedbackBuilder() {
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().score(-0.1).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().score(100.1).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().score(Double.NaN).build());
        assertThrows(IllegalArgumentException.class,
                () -> validFeedbackBuilder().score(Double.POSITIVE_INFINITY).build());
    }

    @Test
    void rejectsMissingOrNullFieldsInQuestionFeedbackBuilder() {
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().questionId(0).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().exerciseType(null).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().prompt(null).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().learnerAnswer(null).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().modelAnswer(null).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().status(null).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().similarityType(null).build());
        assertThrows(IllegalArgumentException.class, () -> validFeedbackBuilder().similarityLabel(null).build());
    }

    @Test
    void rejectsInvalidFieldsAndInconsistentCountsInResultsBuilder() {
        UC12QuestionFeedbackDTO item = validFeedbackBuilder().build();

        assertThrows(IllegalArgumentException.class, () -> UC12ResultsDTO.builder()
                .chapterId(0)
                .overallScore(100.0)
                .questionFeedbacks(Collections.singletonList(item))
                .correctCount(1)
                .incorrectCount(0)
                .unansweredCount(0)
                .build());

        assertThrows(IllegalArgumentException.class, () -> UC12ResultsDTO.builder()
                .chapterId(1)
                .overallScore(105.0)
                .questionFeedbacks(Collections.singletonList(item))
                .correctCount(1)
                .incorrectCount(0)
                .unansweredCount(0)
                .build());

        assertThrows(IllegalArgumentException.class, () -> UC12ResultsDTO.builder()
                .chapterId(1)
                .overallScore(50.0)
                .questionFeedbacks(Collections.emptyList())
                .correctCount(0)
                .incorrectCount(0)
                .unansweredCount(0)
                .build());

        IllegalArgumentException countError = assertThrows(IllegalArgumentException.class,
                () -> UC12ResultsDTO.builder()
                        .chapterId(1)
                        .overallScore(100.0)
                        .questionFeedbacks(Collections.singletonList(item))
                        .correctCount(0)
                        .incorrectCount(1)
                        .unansweredCount(0)
                        .build());
        assertTrue(countError.getMessage().contains("counts"));
    }

    private UC12QuestionFeedbackDTO.Builder validFeedbackBuilder() {
        return UC12QuestionFeedbackDTO.builder()
                .questionId(10)
                .exerciseType(ExerciseTypeEnum.SENTENCE_COMPLETION)
                .prompt("جملہ مکمل کریں")
                .learnerAnswer("درست")
                .modelAnswer("درست")
                .score(100.0)
                .status(QuestionResultStatusEnum.CORRECT)
                .similarityType(UC12SimilarityTypeEnum.NONE)
                .similarityLabel("");
    }
}
