
package edu.persianlearningapp.business;

import java.util.List;
import java.util.Map;

import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;

public interface IExerciseDTOMapper {

    ExercisePresentationDTO toPresentation(
            String exerciseId,
            int chapterId,
            String chapterTitle,
            List<ExerciseQuestionDTO> questions);

    Map<Integer, ExerciseResponseDTO> toResponses(
            ExercisePresentationDTO presentation,
            ExerciseSubmissionDTO submission);
}
