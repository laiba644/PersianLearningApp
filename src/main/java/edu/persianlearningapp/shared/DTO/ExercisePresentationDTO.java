
package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class ExercisePresentationDTO
        implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String exerciseId;
    private final int chapterId;
    private final String chapterTitle;

    private final List<ExerciseQuestionPresentationDTO>
            questions;

    public ExercisePresentationDTO(
            String exerciseId,
            int chapterId,
            String chapterTitle,
            List<ExerciseQuestionPresentationDTO> questions) {

        this.exerciseId = Objects.requireNonNull(
                exerciseId, "exerciseId");

        this.chapterId = chapterId;

        this.chapterTitle = Objects.requireNonNull(
                chapterTitle, "chapterTitle");

        this.questions = Collections.unmodifiableList(
                new ArrayList<>(questions));
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public int getChapterId() {
        return chapterId;
    }

    public String getChapterTitle() {
        return chapterTitle;
    }

    public List<ExerciseQuestionPresentationDTO> getQuestions() {
        return questions;
    }
}
