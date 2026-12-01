package edu.persianlearningapp.shared.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class UC6VocabularyMatchingQuestionDTO extends ExerciseQuestionDTO {

    private static final long serialVersionUID = 1L;
    private final List<UC6MatchingPairDTO> pairs =
            new ArrayList<UC6MatchingPairDTO>();

    public UC6VocabularyMatchingQuestionDTO(int questionId, int chapterId,
            String prompt, int displayOrder) {
        super(questionId, chapterId,
                ExerciseTypeEnum.VOCABULARY_MATCHING,
                prompt, displayOrder);
    }

    public List<UC6MatchingPairDTO> getPairs() {
        return Collections.unmodifiableList(pairs);
    }

    public void setPairs(List<UC6MatchingPairDTO> newPairs) {
        pairs.clear();
        if (newPairs != null) {
            pairs.addAll(newPairs);
        }
    }

    public void addPair(UC6MatchingPairDTO pair) {
        pairs.add(pair);
    }
}