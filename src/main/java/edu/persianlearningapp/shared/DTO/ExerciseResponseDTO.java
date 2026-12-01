package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExerciseResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private final Integer selectedOptionId;
    private final List<MatchingPair> matchingPairs;
    private final String typedAnswer;

    private ExerciseResponseDTO(Integer selectedOptionId, List<MatchingPair> matchingPairs,
            String typedAnswer) {
        this.selectedOptionId = selectedOptionId;
        this.matchingPairs = Collections.unmodifiableList(new ArrayList<>(matchingPairs));
        this.typedAnswer = typedAnswer;
    }

    public static ExerciseResponseDTO unanswered() {
        return new ExerciseResponseDTO(null, Collections.emptyList(), null);
    }

    public static ExerciseResponseDTO forMultipleChoice(int selectedOptionId) {
        return new ExerciseResponseDTO(selectedOptionId, Collections.emptyList(), null);
    }

    public static ExerciseResponseDTO forMatching(List<MatchingPair> matchingPairs) {
        return new ExerciseResponseDTO(null, matchingPairs, null);
    }

    public static ExerciseResponseDTO forTypedAnswer(String typedAnswer) {
        return new ExerciseResponseDTO(null, Collections.emptyList(), typedAnswer);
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

    public static class MatchingPair implements Serializable {

        private static final long serialVersionUID = 1L;
        private final String leftText;
        private final String rightText;

        public MatchingPair(String leftText, String rightText) {
            this.leftText = leftText;
            this.rightText = rightText;
        }

        public String getLeftText() {
            return leftText;
        }

        public String getRightText() {
            return rightText;
        }
    }
}