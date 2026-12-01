package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

public interface IUC6VocabularyMatchingBO {
    List<UC6VocabularyMatchingQuestionDTO> listQuestions(int chapterId);
    UC6VocabularyMatchingQuestionDTO getQuestion(int chapterId, int questionId);
    int addQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs);
    void editQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPairDTO> pairs);
    void deleteQuestion(int chapterId, int questionId, boolean confirmed);
}