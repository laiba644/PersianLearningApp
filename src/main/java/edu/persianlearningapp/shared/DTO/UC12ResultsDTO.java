package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UC12ResultsDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final int chapterId;
    private final double overallScore;
    private final List<UC12QuestionFeedbackDTO> questionFeedbacks;
    private final int correctCount;
    private final int incorrectCount;
    private final int unansweredCount;

    private UC12ResultsDTO(Builder builder) {
        this.chapterId = builder.chapterId;
        this.overallScore = builder.overallScore;
        this.questionFeedbacks = Collections.unmodifiableList(
                new ArrayList<>(builder.questionFeedbacks));
        this.correctCount = builder.correctCount;
        this.incorrectCount = builder.incorrectCount;
        this.unansweredCount = builder.unansweredCount;
    }

    public static Builder builder() {
        return new Builder();
    }

    public int getChapterId() {
        return chapterId;
    }

    public double getOverallScore() {
        return overallScore;
    }

    public List<UC12QuestionFeedbackDTO> getQuestionFeedbacks() {
        return questionFeedbacks;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getIncorrectCount() {
        return incorrectCount;
    }

    public int getUnansweredCount() {
        return unansweredCount;
    }

    public static class Builder {
        private int chapterId;
        private double overallScore;
        private List<UC12QuestionFeedbackDTO> questionFeedbacks;
        private int correctCount;
        private int incorrectCount;
        private int unansweredCount;

        public Builder chapterId(int chapterId) {
            this.chapterId = chapterId;
            return this;
        }

        public Builder overallScore(double overallScore) {
            this.overallScore = overallScore;
            return this;
        }

        public Builder questionFeedbacks(List<UC12QuestionFeedbackDTO> questionFeedbacks) {
            this.questionFeedbacks = questionFeedbacks;
            return this;
        }

        public Builder correctCount(int correctCount) {
            this.correctCount = correctCount;
            return this;
        }

        public Builder incorrectCount(int incorrectCount) {
            this.incorrectCount = incorrectCount;
            return this;
        }

        public Builder unansweredCount(int unansweredCount) {
            this.unansweredCount = unansweredCount;
            return this;
        }

        public UC12ResultsDTO build() {
            if (chapterId <= 0) {
                throw new IllegalArgumentException("Chapter ID must be positive.");
            }
            if (!Double.isFinite(overallScore) || overallScore < 0.0 || overallScore > 100.0) {
                throw new IllegalArgumentException("Overall score must be between 0 and 100.");
            }
            if (questionFeedbacks == null || questionFeedbacks.isEmpty()) {
                throw new IllegalArgumentException("Question feedback list must not be null or empty.");
            }
            if (correctCount < 0 || incorrectCount < 0 || unansweredCount < 0) {
                throw new IllegalArgumentException("Status counts must not be negative.");
            }

            int actualCorrect = 0;
            int actualIncorrect = 0;
            int actualUnanswered = 0;
            for (UC12QuestionFeedbackDTO item : questionFeedbacks) {
                if (item == null) {
                    throw new IllegalArgumentException("Question feedback entry must not be null.");
                }
                if (item.getStatus() == QuestionResultStatusEnum.CORRECT) {
                    actualCorrect++;
                } else if (item.getStatus() == QuestionResultStatusEnum.INCORRECT) {
                    actualIncorrect++;
                } else if (item.getStatus() == QuestionResultStatusEnum.UNANSWERED) {
                    actualUnanswered++;
                }
            }
            if (correctCount != actualCorrect
                    || incorrectCount != actualIncorrect
                    || unansweredCount != actualUnanswered) {
                throw new IllegalArgumentException("Status counts must match question feedback statuses.");
            }

            return new UC12ResultsDTO(this);
        }
    }
}
