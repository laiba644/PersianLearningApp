
package edu.persianlearningapp.business;

import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

public class UC11MultipleChoiceEvaluationBO implements IUC11EvaluationBO {

    @Override
    public ExerciseTypeEnum getExerciseType() {
        return ExerciseTypeEnum.MULTIPLE_CHOICE;
    }

    @Override
    public boolean isUnanswered(ExerciseQuestionDTO question,
            ExerciseResponseDTO response) {

        return response == null
                || response.getSelectedOptionId() == null;
    }

    @Override
    public QuestionResultDTO evaluate(ExerciseQuestionDTO question,
            ExerciseResponseDTO response) {

        if (!(question instanceof UC5MultipleChoiceQuestionDTO)) {
            throw new BusinessException(
                    "سوال کی قسم درست نہیں ہے۔");
        }

        UC5MultipleChoiceQuestionDTO mcq =
                (UC5MultipleChoiceQuestionDTO) question;

        UC5AnswerOptionDTO correctOption = getCorrectOption(mcq);

        String learnerAnswer = "";
        double score = 0.0;

        QuestionResultStatusEnum status;

        if (isUnanswered(mcq, response)) {

            status = QuestionResultStatusEnum.UNANSWERED;

        } else {

            int selectedOptionId = response.getSelectedOptionId();

            UC5AnswerOptionDTO selectedOption = null;

            for (UC5AnswerOptionDTO option : mcq.getOptions()) {

                if (option.getOptionId() == selectedOptionId) {
                    selectedOption = option;
                    break;
                }
            }

            if (selectedOption == null) {
                throw new BusinessException(
                        "منتخب اختیار اس سوال کا حصہ نہیں ہے۔");
            }

            learnerAnswer = selectedOption.getOptionText();

            if (selectedOptionId == correctOption.getOptionId()) {

                score = 100.0;
                status = QuestionResultStatusEnum.CORRECT;

            } else {

                status = QuestionResultStatusEnum.INCORRECT;
            }
        }

        return new QuestionResultDTO(
                mcq.getQuestionId(),
                getExerciseType(),
                mcq.getPrompt(),
                learnerAnswer,
                correctOption.getOptionText(),
                score,
                status);
    }

    private UC5AnswerOptionDTO getCorrectOption(
            UC5MultipleChoiceQuestionDTO question) {

        UC5AnswerOptionDTO correctOption = null;

        for (UC5AnswerOptionDTO option : question.getOptions()) {

            if (option == null) {
                throw new BusinessException(
                        "اختیار کی معلومات مکمل نہیں ہیں۔");
            }

            if (option.isCorrect()) {

                if (correctOption != null) {
                    throw new BusinessException(
                            "سوال میں ایک سے زیادہ درست اختیارات ہیں۔");
                }

                correctOption = option;
            }
        }

        if (correctOption == null) {
            throw new BusinessException(
                    "سوال کا درست اختیار موجود نہیں ہے۔");
        }

        return correctOption;
    }
}
