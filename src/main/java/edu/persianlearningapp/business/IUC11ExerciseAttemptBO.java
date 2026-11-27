
package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.DTO.ExerciseResultDTO;

public interface IUC11ExerciseAttemptBO {

    int getChapterId();

    List<ExerciseQuestionDTO> getQuestions();

    int getCurrentQuestionIndex();

    ExerciseQuestionDTO getCurrentQuestion();

    UC11ExerciseAttemptBO.Phase getPhase();

    ExerciseResultDTO getResult();

    ExerciseResponseDTO getResponse(int questionId);

    List<Integer> getUnansweredQuestionIds();

    void saveResponse(int questionId,
            ExerciseResponseDTO response);

    void goToQuestion(int questionIndex);

    List<Integer> requestSubmission();

    void cancelSubmission();

    ExerciseResultDTO confirmSubmission();
}
