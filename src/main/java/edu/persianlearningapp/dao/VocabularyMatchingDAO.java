package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.VocabularyMatchingQuestion;

public interface VocabularyMatchingDAO {
    List<VocabularyMatchingQuestion> findVocabularyMatchingByChapterId(int chapterId);

    VocabularyMatchingQuestion findVocabularyMatchingById(int chapterId, int questionId);

    int insertVocabularyMatching(VocabularyMatchingQuestion question);

    boolean updateVocabularyMatching(VocabularyMatchingQuestion question);

    boolean deleteVocabularyMatching(int chapterId, int questionId);
}