package edu.persianlearningapp.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UC6VocabularyMatchingQuestion extends ExerciseQuestion {
    private final List<UC6MatchingPair> pairs =
            new ArrayList<UC6MatchingPair>();

    public UC6VocabularyMatchingQuestion(int questionId, int chapterId,
            String prompt, int displayOrder) {
        super(questionId, chapterId,
                ExerciseTypeEnum.VOCABULARY_MATCHING,
                prompt, displayOrder);
    }

    public List<UC6MatchingPair> getPairs() {
        return Collections.unmodifiableList(pairs);
    }

    public void setPairs(List<UC6MatchingPair> newPairs) {
        pairs.clear();
        if (newPairs != null) {
            pairs.addAll(newPairs);
        }
    }

    public void addPair(UC6MatchingPair pair) {
        pairs.add(pair);
    }
}