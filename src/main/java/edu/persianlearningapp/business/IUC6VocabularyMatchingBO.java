package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.DTO.UC6VocabularyMatchingQuestionDTO;
import java.util.List;

public interface IUC6VocabularyMatchingBO {
    List<UC6VocabularyMatchingQuestionDTO> listQuestions(int chapterId);
    UC6VocabularyMatchingQuestionDTO getQuestion(int chapterId, int questionId);
    int addQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs);
    void editQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPairDTO> pairs);
    void deleteQuestion(int chapterId, int questionId, boolean confirmed);
}