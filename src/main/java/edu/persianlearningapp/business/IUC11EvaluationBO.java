
package edu.persianlearningapp.business;

import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;

public interface IUC11EvaluationBO {

    ExerciseTypeEnum getExerciseType();

    boolean isUnanswered(ExerciseQuestionDTO question,
            ExerciseResponseDTO response);

    QuestionResultDTO evaluate(ExerciseQuestionDTO question,
            ExerciseResponseDTO response);
}
