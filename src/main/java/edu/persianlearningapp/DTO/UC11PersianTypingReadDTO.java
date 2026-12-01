
package edu.persianlearningapp.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;

public final class UC11PersianTypingReadDTO
        extends ExerciseQuestionDTO {

    private final String modelAnswer;
    private final List<String> alternatives;

    public UC11PersianTypingReadDTO(int questionId, int chapterId,
            String prompt, int displayOrder, String modelAnswer,
            List<String> alternatives) {

        super(questionId, chapterId,
                ExerciseTypeEnum.PERSIAN_TYPING,
                prompt, displayOrder);

        this.modelAnswer = modelAnswer;

        this.alternatives = alternatives == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(
                        new ArrayList<>(alternatives));
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public List<String> getAlternatives() {
        return alternatives;
    }
}
