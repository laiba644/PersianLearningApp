
package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.DTO.QuestionResultDTO;

public interface IUC11EvaluationBO {

    ExerciseTypeEnum getExerciseType();

    boolean isUnanswered(ExerciseQuestionDTO question,
            ExerciseResponseDTO response);

    QuestionResultDTO evaluate(ExerciseQuestionDTO question,
            ExerciseResponseDTO response);
}
