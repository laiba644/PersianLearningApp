package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;

public class UC12QuestionFeedbackDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final int questionId;
    private final ExerciseTypeEnum exerciseType;
    private final String prompt;
    private final String learnerAnswer;
    private final String modelAnswer;
    private final double score;
    private final QuestionResultStatusEnum status;
    private final UC12SimilarityTypeEnum similarityType;
    private final String similarityLabel;

    private UC12QuestionFeedbackDTO(Builder builder) {
        this.questionId = builder.questionId;
        this.exerciseType = builder.exerciseType;
        this.prompt = builder.prompt;
        this.learnerAnswer = builder.learnerAnswer;
        this.modelAnswer = builder.modelAnswer;
        this.score = builder.score;
        this.status = builder.status;
        this.similarityType = builder.similarityType;
        this.similarityLabel = builder.similarityLabel;
    }

    public static Builder builder() {
        return new Builder();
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

    public UC12SimilarityTypeEnum getSimilarityType() {
        return similarityType;
    }

    public String getSimilarityLabel() {
        return similarityLabel;
    }

    public static class Builder {
        private int questionId;
        private ExerciseTypeEnum exerciseType;
        private String prompt;
        private String learnerAnswer = "";
        private String modelAnswer;
        private double score;
        private QuestionResultStatusEnum status;
        private UC12SimilarityTypeEnum similarityType = UC12SimilarityTypeEnum.NONE;
        private String similarityLabel = "";

        public Builder questionId(int questionId) {
            this.questionId = questionId;
            return this;
        }

        public Builder exerciseType(ExerciseTypeEnum exerciseType) {
            this.exerciseType = exerciseType;
            return this;
        }

        public Builder prompt(String prompt) {
            this.prompt = prompt;
            return this;
        }

        public Builder learnerAnswer(String learnerAnswer) {
            this.learnerAnswer = learnerAnswer;
            return this;
        }

        public Builder modelAnswer(String modelAnswer) {
            this.modelAnswer = modelAnswer;
            return this;
        }

        public Builder score(double score) {
            this.score = score;
            return this;
        }

        public Builder status(QuestionResultStatusEnum status) {
            this.status = status;
            return this;
        }

        public Builder similarityType(UC12SimilarityTypeEnum similarityType) {
            this.similarityType = similarityType;
            return this;
        }

        public Builder similarityLabel(String similarityLabel) {
            this.similarityLabel = similarityLabel;
            return this;
        }

        public UC12QuestionFeedbackDTO build() {
            if (questionId <= 0) {
                throw new IllegalArgumentException("Question ID must be positive.");
            }
            if (exerciseType == null) {
                throw new IllegalArgumentException("Exercise type must not be null.");
            }
            if (prompt == null) {
                throw new IllegalArgumentException("Prompt must not be null.");
            }
            if (learnerAnswer == null) {
                throw new IllegalArgumentException("Learner answer must not be null.");
            }
            if (modelAnswer == null) {
                throw new IllegalArgumentException("Model answer must not be null.");
            }
            if (!Double.isFinite(score) || score < 0.0 || score > 100.0) {
                throw new IllegalArgumentException("Score must be between 0 and 100.");
            }
            if (status == null) {
                throw new IllegalArgumentException("Status must not be null.");
            }
            if (similarityType == null) {
                throw new IllegalArgumentException("Similarity type must not be null.");
            }
            if (similarityLabel == null) {
                throw new IllegalArgumentException("Similarity label must not be null.");
            }
            return new UC12QuestionFeedbackDTO(this);
        }
    }
}
