
package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class ExerciseSubmissionDTO
        implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String exerciseId;
    private final int chapterId;
    private final boolean confirmed;

    private final List<ExerciseQuestionSubmissionDTO>
            responses;

    public ExerciseSubmissionDTO(
            String exerciseId,
            int chapterId,
            boolean confirmed,
            List<ExerciseQuestionSubmissionDTO> responses) {

        this.exerciseId = Objects.requireNonNull(
                exerciseId, "exerciseId");

        this.chapterId = chapterId;
        this.confirmed = confirmed;

        this.responses = Collections.unmodifiableList(
                new ArrayList<>(responses));
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public int getChapterId() {
        return chapterId;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public List<ExerciseQuestionSubmissionDTO> getResponses() {
        return responses;
    }
}
