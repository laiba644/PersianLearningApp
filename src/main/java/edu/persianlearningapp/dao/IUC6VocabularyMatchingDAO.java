package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

public interface IUC6VocabularyMatchingDAO {
    List<UC6VocabularyMatchingQuestionDTO> findVocabularyMatchingByChapterId(int chapterId);

    UC6VocabularyMatchingQuestionDTO findVocabularyMatchingById(int chapterId, int questionId);

    int insertVocabularyMatching(UC6VocabularyMatchingQuestionDTO question);

    boolean updateVocabularyMatching(UC6VocabularyMatchingQuestionDTO question);

    boolean deleteVocabularyMatching(int chapterId, int questionId);
}