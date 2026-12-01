
package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ExerciseQuestionSubmissionDTO
        implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int questionId;
    private final Integer selectedOptionId;
    private final List<MatchingPair> matchingPairs;
    private final String typedAnswer;

    private ExerciseQuestionSubmissionDTO(
            int questionId,
            Integer selectedOptionId,
            List<MatchingPair> matchingPairs,
            String typedAnswer) {

        this.questionId = questionId;
        this.selectedOptionId = selectedOptionId;

        this.matchingPairs = Collections.unmodifiableList(
                new ArrayList<>(matchingPairs));

        this.typedAnswer = typedAnswer;
    }

    public static ExerciseQuestionSubmissionDTO unanswered(
            int questionId) {

        return new ExerciseQuestionSubmissionDTO(
                questionId, null,
                Collections.emptyList(), null);
    }

    public static ExerciseQuestionSubmissionDTO forMultipleChoice(
            int questionId, int selectedOptionId) {

        return new ExerciseQuestionSubmissionDTO(
                questionId, selectedOptionId,
                Collections.emptyList(), null);
    }

    public static ExerciseQuestionSubmissionDTO forMatching(
            int questionId, List<MatchingPair> matchingPairs) {

        return new ExerciseQuestionSubmissionDTO(
                questionId, null, matchingPairs, null);
    }

    public static ExerciseQuestionSubmissionDTO forTypedAnswer(
            int questionId, String typedAnswer) {

        return new ExerciseQuestionSubmissionDTO(
                questionId, null,
                Collections.emptyList(), typedAnswer);
    }

    public int getQuestionId() {
        return questionId;
    }

    public Integer getSelectedOptionId() {
        return selectedOptionId;
    }

    public List<MatchingPair> getMatchingPairs() {
        return matchingPairs;
    }

    public String getTypedAnswer() {
        return typedAnswer;
    }

    public static final class MatchingPair
            implements Serializable {

        private static final long serialVersionUID = 1L;

        private final int leftChoiceId;
        private final int rightChoiceId;

        public MatchingPair(
                int leftChoiceId, int rightChoiceId) {

            this.leftChoiceId = leftChoiceId;
            this.rightChoiceId = rightChoiceId;
        }

        public int getLeftChoiceId() {
            return leftChoiceId;
        }

        public int getRightChoiceId() {
            return rightChoiceId;
        }
    }
}
