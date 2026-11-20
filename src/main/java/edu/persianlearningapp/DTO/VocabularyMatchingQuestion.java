package edu.persianlearningapp.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class VocabularyMatchingQuestion extends ExerciseQuestion {
    private final List<MatchingPair> pairs =
            new ArrayList<MatchingPair>();

    public VocabularyMatchingQuestion(int questionId, int chapterId,
            String prompt, int displayOrder) {
        super(questionId, chapterId,
                ExerciseTypeEnum.VOCABULARY_MATCHING,
                prompt, displayOrder);
    }

    public List<MatchingPair> getPairs() {
        return Collections.unmodifiableList(pairs);
    }

    public void setPairs(List<MatchingPair> newPairs) {
        pairs.clear();
        if (newPairs != null) {
            pairs.addAll(newPairs);
        }
    }

    public void addPair(MatchingPair pair) {
        pairs.add(pair);
    }
}