package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;

public abstract class ExerciseQuestionDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private int questionId;
    private final int chapterId;
    private final ExerciseTypeEnum exerciseType;
    private String prompt;
    private int displayOrder;
    protected ExerciseQuestionDTO(int questionId, int chapterId,
            ExerciseTypeEnum exerciseType, String prompt, int displayOrder) {
        this.questionId = questionId;
        this.chapterId = chapterId;
        this.exerciseType = exerciseType;
        this.prompt = prompt;
        this.displayOrder = displayOrder;
    }
    public int getQuestionId() {
        return questionId;
    }
    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }
    public int getChapterId() {
        return chapterId;
    }
    public ExerciseTypeEnum getExerciseType() {
        return exerciseType;
    }
    public String getPrompt() {
        return prompt;
    }
    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }
    public int getDisplayOrder() {
        return displayOrder;
    }
    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}