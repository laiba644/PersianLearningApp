package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExerciseResultDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final int chapterId;
    private final double overallScore;
    private final List<QuestionResultDTO> questionResults;

    public ExerciseResultDTO(int chapterId, double overallScore,
            List<QuestionResultDTO> questionResults) {
        this.chapterId = chapterId;
        this.overallScore = overallScore;
        this.questionResults = Collections.unmodifiableList(new ArrayList<>(questionResults));
    }

    public int getChapterId() {
        return chapterId;
    }

    public double getOverallScore() {
        return overallScore;
    }

    public List<QuestionResultDTO> getQuestionResults() {
        return questionResults;
    }
}