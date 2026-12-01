package edu.persianlearningapp.business;

import java.util.ArrayList;
import java.util.List;

import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC12QuestionFeedbackDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC12SimilarityTypeEnum;

public class UC12ResultsBO implements IUC12ResultsBO {

    @Override
    public UC12ResultsDTO prepareResults(ExerciseResultDTO result) {
        if (result == null
                || result.getQuestionResults() == null
                || result.getQuestionResults().isEmpty()) {
            throw new BusinessException("نتائج کی معلومات دستیاب نہیں ہیں۔");
        }

        List<UC12QuestionFeedbackDTO> feedbacks = new ArrayList<>();
        int correctCount = 0;
        int incorrectCount = 0;
        int unansweredCount = 0;

        for (QuestionResultDTO qr : result.getQuestionResults()) {
            if (qr == null) {
                throw new BusinessException("سوال کے نتیجے کی معلومات نامکمل ہیں۔");
            }

            QuestionResultStatusEnum status = qr.getStatus();
            if (status == QuestionResultStatusEnum.CORRECT) {
                correctCount++;
            } else if (status == QuestionResultStatusEnum.INCORRECT) {
                incorrectCount++;
            } else if (status == QuestionResultStatusEnum.UNANSWERED) {
                unansweredCount++;
            }

            UC12SimilarityTypeEnum similarityType = deriveSimilarityType(qr.getExerciseType());
            String similarityLabel = buildSimilarityLabel(similarityType, status);

            try {
                UC12QuestionFeedbackDTO feedback = UC12QuestionFeedbackDTO.builder()
                        .questionId(qr.getQuestionId())
                        .exerciseType(qr.getExerciseType())
                        .prompt(nonNull(qr.getPrompt()))
                        .learnerAnswer(nonNull(qr.getLearnerAnswer()))
                        .modelAnswer(nonNull(qr.getModelAnswer()))
                        .score(qr.getScore())
                        .status(status)
                        .similarityType(similarityType)
                        .similarityLabel(similarityLabel)
                        .build();
                feedbacks.add(feedback);
            } catch (IllegalArgumentException e) {
                throw new BusinessException("سوال کے نتیجے کی معلومات درست نہیں ہیں: " + e.getMessage(), e);
            }
        }

        try {
            return UC12ResultsDTO.builder()
                    .chapterId(result.getChapterId())
                    .overallScore(result.getOverallScore())
                    .questionFeedbacks(feedbacks)
                    .correctCount(correctCount)
                    .incorrectCount(incorrectCount)
                    .unansweredCount(unansweredCount)
                    .build();
        } catch (IllegalArgumentException e) {
            throw new BusinessException("مشق کے نتائج کی معلومات درست نہیں ہیں: " + e.getMessage(), e);
        }
    }

    private UC12SimilarityTypeEnum deriveSimilarityType(ExerciseTypeEnum exerciseType) {
        if (exerciseType == null) {
            return UC12SimilarityTypeEnum.NONE;
        }
        switch (exerciseType) {
        case TRANSLATION:
            return UC12SimilarityTypeEnum.BLEU;
        case PERSIAN_TYPING:
            return UC12SimilarityTypeEnum.LEVENSHTEIN;
        default:
            return UC12SimilarityTypeEnum.NONE;
        }
    }

    private String buildSimilarityLabel(UC12SimilarityTypeEnum similarityType,
            QuestionResultStatusEnum status) {
        if (status == QuestionResultStatusEnum.UNANSWERED) {
            return "";
        }
        switch (similarityType) {
        case BLEU:
            return "مشابہت پر مبنی اسکور (BLEU — متنی مشابہت)";
        case LEVENSHTEIN:
            return "مشابہت پر مبنی اسکور (Levenshtein — حرفی مشابہت)";
        default:
            return "";
        }
    }

    private String nonNull(String value) {
        return value == null ? "" : value;
    }
}
