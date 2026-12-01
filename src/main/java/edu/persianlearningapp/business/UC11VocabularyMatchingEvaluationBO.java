
package edu.persianlearningapp.business;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

public class UC11VocabularyMatchingEvaluationBO
        implements IUC11EvaluationBO {

    @Override
    public ExerciseTypeEnum getExerciseType() {
        return ExerciseTypeEnum.VOCABULARY_MATCHING;
    }

    @Override
    public boolean isUnanswered(ExerciseQuestionDTO question,
            ExerciseResponseDTO response) {

        if (response == null) {
            return true;
        }

        for (ExerciseResponseDTO.MatchingPair pair
                : response.getMatchingPairs()) {

            if (isCompletePair(pair)) {
                return false;
            }
        }

        return true;
    }

    @Override
    public QuestionResultDTO evaluate(ExerciseQuestionDTO question,
            ExerciseResponseDTO response) {

        if (!(question instanceof UC6VocabularyMatchingQuestionDTO)) {
            throw new BusinessException(
                    "سوال کی قسم درست نہیں ہے۔");
        }

        UC6VocabularyMatchingQuestionDTO matchingQuestion =
                (UC6VocabularyMatchingQuestionDTO) question;

        Map<String, String> correctPairs = new HashMap<>();
        Set<String> rightTexts = new HashSet<>();

        StringBuilder modelAnswer = new StringBuilder();

        // Load and validate administrator-defined pairs.
        for (UC6MatchingPairDTO pair : matchingQuestion.getPairs()) {

            if (pair == null
                    || isBlank(pair.getLeftText())
                    || isBlank(pair.getRightText())
                    || correctPairs.containsKey(pair.getLeftText())
                    || !rightTexts.add(pair.getRightText())) {

                throw new BusinessException(
                        "سوال کے درست جوڑوں کی معلومات نامکمل یا متضاد ہیں۔");
            }

            correctPairs.put(
                    pair.getLeftText(), pair.getRightText());

            appendPair(modelAnswer,
                    pair.getLeftText(), pair.getRightText());
        }

        if (correctPairs.size() < UC6VocabularyMatchingBO.MIN_PAIRS) {

            throw new BusinessException(
                    "کم از کم دو مکمل جوڑے درکار ہیں۔");
        }

        Set<String> countedPairs = new HashSet<>();

        StringBuilder learnerAnswer = new StringBuilder();

        // Evaluate learner-created pairs.
        if (response != null) {

            for (ExerciseResponseDTO.MatchingPair pair
                    : response.getMatchingPairs()) {

                if (!isCompletePair(pair)) {
                    continue;
                }

                String left = pair.getLeftText();
                String right = pair.getRightText();

                appendPair(learnerAnswer, left, right);

                if (right.equals(correctPairs.get(left))) {
                    countedPairs.add(left);
                }
            }
        }

        // Calculate question percentage score.
        double score = 100.0 * countedPairs.size()
                / correctPairs.size();

        QuestionResultStatusEnum status;

        if (isUnanswered(question, response)) {

            status = QuestionResultStatusEnum.UNANSWERED;

        } else if (countedPairs.size() == correctPairs.size()) {

            status = QuestionResultStatusEnum.CORRECT;

        } else {

            status = QuestionResultStatusEnum.INCORRECT;
        }

        return new QuestionResultDTO(
                matchingQuestion.getQuestionId(),
                getExerciseType(),
                matchingQuestion.getPrompt(),
                learnerAnswer.toString(),
                modelAnswer.toString(),
                score,
                status);
    }

    private boolean isCompletePair(
            ExerciseResponseDTO.MatchingPair pair) {

        return pair != null
                && !isBlank(pair.getLeftText())
                && !isBlank(pair.getRightText());
    }

    private boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }

    private void appendPair(StringBuilder answer,
            String left, String right) {

        if (answer.length() > 0) {
            answer.append("\n");
        }

        answer.append(left)
                .append(" — ")
                .append(right);
    }
}
