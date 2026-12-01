
package edu.persianlearningapp.business;

import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;

public class UC11SentenceCompletionEvaluationBO
        implements IUC11EvaluationBO {

    @Override
    public ExerciseTypeEnum getExerciseType() {
        return ExerciseTypeEnum.SENTENCE_COMPLETION;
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

        if (!(question instanceof UC7SentenceCompletionQuestionDTO)) {
            throw new BusinessException(
                    "سوال کی قسم درست نہیں ہے۔");
        }

        UC7SentenceCompletionQuestionDTO completionQuestion =
                (UC7SentenceCompletionQuestionDTO) question;

        String modelAnswer = completionQuestion.getModelCompletion();

        String normalizedModelAnswer =
                TextNormalizer.normalize(modelAnswer);

        if (normalizedModelAnswer.isEmpty()) {
            throw new BusinessException(
                    "سوال کا درست جواب موجود نہیں ہے۔");
        }

        String learnerAnswer = response == null
                || response.getTypedAnswer() == null
                ? "" : response.getTypedAnswer();

        String normalizedLearnerAnswer =
                TextNormalizer.normalize(learnerAnswer);

        boolean correct =
                normalizedLearnerAnswer.equals(normalizedModelAnswer);

        // Compare with all accepted alternatives.
        for (UC7UC8AcceptedAlternative alternative
                : completionQuestion.getAlternatives()) {

            if (alternative == null) {
                throw new BusinessException(
                        "متبادل جواب کی معلومات درست نہیں ہیں۔");
            }

            String normalizedAlternative =
                    TextNormalizer.normalize(
                            alternative.getAnswerText());

            if (normalizedAlternative.isEmpty()) {
                throw new BusinessException(
                        "متبادل جواب خالی نہیں ہو سکتا۔");
            }

            if (normalizedLearnerAnswer.equals(normalizedAlternative)) {
                correct = true;
            }
        }

        double score = 0.0;
        QuestionResultStatusEnum status;

        if (isUnanswered(question, response)) {

            status = QuestionResultStatusEnum.UNANSWERED;

        } else if (correct) {

            score = 100.0;
            status = QuestionResultStatusEnum.CORRECT;

        } else {

            status = QuestionResultStatusEnum.INCORRECT;
        }

        return new QuestionResultDTO(
                completionQuestion.getQuestionId(),
                getExerciseType(),
                completionQuestion.getPrompt(),
                learnerAnswer,
                modelAnswer,
                score,
                status);
    }
}
