
package edu.persianlearningapp.business;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

public class UC11TranslationEvaluationBO
        implements IUC11EvaluationBO {

    @Override
    public ExerciseTypeEnum getExerciseType() {
        return ExerciseTypeEnum.TRANSLATION;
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

        if (!(question instanceof UC8TranslationQuestionDTO)) {
            throw new BusinessException(
                    "سوال کی قسم درست نہیں ہے۔");
        }

        UC8TranslationQuestionDTO translationQuestion =
                (UC8TranslationQuestionDTO) question;

        String modelAnswer = translationQuestion.getModelTranslation();

        if (TextNormalizer.normalize(modelAnswer).isEmpty()) {
            throw new BusinessException(
                    "سوال کا نمونہ ترجمہ موجود نہیں ہے۔");
        }

        String learnerAnswer = response == null
                || response.getTypedAnswer() == null
                ? "" : response.getTypedAnswer();

        boolean unanswered = isUnanswered(question, response);

        double highestScore = unanswered ? 0.0
                : calculateBLEU(learnerAnswer, modelAnswer);

        for (UC7UC8AcceptedAlternative alternative
                : translationQuestion.getAlternatives()) {

            if (alternative == null
                    || TextNormalizer.normalize(
                            alternative.getAnswerText()).isEmpty()) {
                throw new BusinessException(
                        "متبادل ترجمے کی معلومات درست نہیں ہیں۔");
            }

            if (!unanswered) {
                double alternativeScore = calculateBLEU(
                        learnerAnswer, alternative.getAnswerText());

                highestScore = Math.max(highestScore, alternativeScore);
            }
        }

        QuestionResultStatusEnum status = unanswered
                ? QuestionResultStatusEnum.UNANSWERED
                : QuestionResultStatusEnum.SIMILARITY;

        return new QuestionResultDTO(
                translationQuestion.getQuestionId(),
                getExerciseType(),
                translationQuestion.getSourceText(),
                learnerAnswer,
                modelAnswer,
                highestScore * 100.0,
                status);
    }

    public double calculateBLEU(String response, String reference) {

        String[] candidateTokens = tokenize(response);
        String[] referenceTokens = tokenize(reference);

        int candidateLength = candidateTokens.length;
        int referenceLength = referenceTokens.length;

        if (candidateLength == 0 || referenceLength == 0) {
            return 0.0;
        }

        int highestOrder = Math.min(4, candidateLength);
        double logSum = 0.0;

        for (int n = 1; n <= highestOrder; n++) {

            Map<List<String>, Integer> candidateCounts =
                    countNGrams(candidateTokens, n);

            Map<List<String>, Integer> referenceCounts =
                    countNGrams(referenceTokens, n);

            int clippedMatchCount = 0;

            for (Map.Entry<List<String>, Integer> entry
                    : candidateCounts.entrySet()) {

                int referenceCount = referenceCounts.getOrDefault(
                        entry.getKey(), 0);

                clippedMatchCount += Math.min(
                        entry.getValue(), referenceCount);
            }

            int candidateNgramCount = candidateLength - n + 1;

            double smoothedPrecision = (clippedMatchCount + 1.0)
                    / (candidateNgramCount + 1.0);

            logSum += Math.log(smoothedPrecision);
        }

        double brevityPenalty = candidateLength > referenceLength
                ? 1.0
                : Math.exp(1.0 - (double) referenceLength
                        / candidateLength);

        double bleu = brevityPenalty
                * Math.exp(logSum / highestOrder);

        return Math.max(0.0, Math.min(1.0, bleu));
    }

    private String[] tokenize(String text) {

        String normalizedText = TextNormalizer.normalize(text);

        if (normalizedText.isEmpty()) {
            return new String[0];
        }

        return normalizedText.split(" ");
    }

    private Map<List<String>, Integer> countNGrams(
            String[] tokens, int n) {

        Map<List<String>, Integer> counts = new HashMap<>();
        List<String> words = Arrays.asList(tokens);

        for (int i = 0; i + n <= tokens.length; i++) {

            List<String> ngram = words.subList(i, i + n);

            counts.put(ngram, counts.getOrDefault(ngram, 0) + 1);
        }

        return counts;
    }
}
