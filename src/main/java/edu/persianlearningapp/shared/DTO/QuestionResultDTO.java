package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;

public class QuestionResultDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final int questionId;
    private final ExerciseTypeEnum exerciseType;
    private final String prompt;
    private final String learnerAnswer;
    private final String modelAnswer;
    private final double score;
    private final QuestionResultStatusEnum status;

    public QuestionResultDTO(int questionId, ExerciseTypeEnum exerciseType, String prompt,
            String learnerAnswer, String modelAnswer, double score, QuestionResultStatusEnum status) {
        this.questionId = questionId;
        this.exerciseType = exerciseType;
        this.prompt = prompt;
        this.learnerAnswer = learnerAnswer;
        this.modelAnswer = modelAnswer;
        this.score = score;
        this.status = status;
    }

    public int getQuestionId() {
        return questionId;
    }

    public ExerciseTypeEnum getExerciseType() {
        return exerciseType;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getLearnerAnswer() {
        return learnerAnswer;
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public double getScore() {
        return score;
    }

    public QuestionResultStatusEnum getStatus() {
        return status;
    }
}