
package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.UC11PersianTypingReadDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;

public class UC11PersianTypingEvaluationBO
        implements IUC11EvaluationBO {

    @Override
    public ExerciseTypeEnum getExerciseType() {
        return ExerciseTypeEnum.PERSIAN_TYPING;
    }

    @Override
    public boolean isUnanswered(ExerciseQuestionDTO question,
            ExerciseResponseDTO response) {

        return response == null
                || TextNormalizer.normalize(
                        response.getTypedAnswer()).isEmpty();
    }

    @Override
    public QuestionResultDTO evaluate(ExerciseQuestionDTO question,
            ExerciseResponseDTO response) {

        if (!(question instanceof UC11PersianTypingReadDTO)) {
            throw new BusinessException(
                    "سوال کی قسم درست نہیں ہے۔");
        }

        UC11PersianTypingReadDTO typingQuestion =
                (UC11PersianTypingReadDTO) question;

        String modelAnswer = typingQuestion.getModelAnswer();

        if (TextNormalizer.normalize(modelAnswer).isEmpty()) {
            throw new BusinessException(
                    "سوال کا نمونہ جواب موجود نہیں ہے۔");
        }

        String learnerAnswer = response == null
                || response.getTypedAnswer() == null
                ? "" : response.getTypedAnswer();

        boolean unanswered = isUnanswered(question, response);

        double highestScore = unanswered ? 0.0
                : calculateSimilarity(learnerAnswer, modelAnswer);

        // Evaluate every accepted alternative.
        for (String alternative : typingQuestion.getAlternatives()) {

            if (TextNormalizer.normalize(alternative).isEmpty()) {
                throw new BusinessException(
                        "متبادل جواب خالی نہیں ہو سکتا۔");
            }

            if (!unanswered) {

                highestScore = Math.max(
                        highestScore,
                        calculateSimilarity(
                                learnerAnswer, alternative));
            }
        }

        QuestionResultStatusEnum status = unanswered
                ? QuestionResultStatusEnum.UNANSWERED
                : QuestionResultStatusEnum.SIMILARITY;

        return new QuestionResultDTO(
                typingQuestion.getQuestionId(),
                getExerciseType(),
                typingQuestion.getPrompt(),
                learnerAnswer,
                modelAnswer,
                highestScore * 100.0,
                status);
    }

    public int calculateLevenshteinDistance(
            String first, String second) {

        int[] a = first.codePoints().toArray();
        int[] b = second.codePoints().toArray();

        // Keep the shorter string in the columns.
        if (a.length < b.length) {

            int[] temp = a;
            a = b;
            b = temp;
        }

        int[] previous = new int[b.length + 1];
        int[] current = new int[b.length + 1];

        // Initialize the first row.
        for (int j = 0; j <= b.length; j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= a.length; i++) {

            current[0] = i;

            for (int j = 1; j <= b.length; j++) {

                int cost = a[i - 1] == b[j - 1]
                        ? 0 : 1;

                int insertion = current[j - 1] + 1;

                int deletion = previous[j] + 1;

                int substitution = previous[j - 1] + cost;

                current[j] = Math.min(
                        Math.min(insertion, deletion),
                        substitution);
            }

            int[] temp = previous;
            previous = current;
            current = temp;
        }

        return previous[b.length];
    }

    public double calculateSimilarity(
            String response, String reference) {

        String normalizedResponse =
                TextNormalizer.normalize(response);

        String normalizedReference =
                TextNormalizer.normalize(reference);

        if (normalizedResponse.isEmpty()
                || normalizedReference.isEmpty()) {
            return 0.0;
        }

        int distance = calculateLevenshteinDistance(
                normalizedResponse, normalizedReference);

        int responseLength = normalizedResponse.codePointCount(
                0, normalizedResponse.length());

        int referenceLength = normalizedReference.codePointCount(
                0, normalizedReference.length());

        int maxLength = Math.max(
                responseLength, referenceLength);

        return Math.max(
                0.0,
                1.0 - (double) distance / maxLength);
    }
}
