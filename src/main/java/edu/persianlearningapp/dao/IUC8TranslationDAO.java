package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

public interface IUC8TranslationDAO {

    List<UC8TranslationQuestionDTO> findByChapterId(int chapterId);

    UC8TranslationQuestionDTO findTranslationById(int questionId);

    int insert(UC8TranslationQuestionDTO question);

    boolean update(UC8TranslationQuestionDTO question);

    boolean deleteTranslation(int chapterId, int questionId);
}
