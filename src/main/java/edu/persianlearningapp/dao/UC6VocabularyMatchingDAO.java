package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.UC6VocabularyMatchingQuestion;

public interface UC6VocabularyMatchingDAO {
    List<UC6VocabularyMatchingQuestion> findVocabularyMatchingByChapterId(int chapterId);

    UC6VocabularyMatchingQuestion findVocabularyMatchingById(int chapterId, int questionId);

    int insertVocabularyMatching(UC6VocabularyMatchingQuestion question);

    boolean updateVocabularyMatching(UC6VocabularyMatchingQuestion question);

    boolean deleteVocabularyMatching(int chapterId, int questionId);
}