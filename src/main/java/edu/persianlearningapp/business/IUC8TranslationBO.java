package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

public interface IUC8TranslationBO {
    boolean isTranslationEnabled(int chapterId);
    List<UC8TranslationQuestionDTO> listQuestions(int chapterId);
    UC8TranslationQuestionDTO getQuestion(int questionId);
    int addQuestion(UC8TranslationQuestionDTO question);
    void updateQuestion(UC8TranslationQuestionDTO question);
    void deleteQuestion(int chapterId, int questionId, boolean confirmed);
}
