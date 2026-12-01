package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;

public interface IUC7SentenceCompletionBO {
    int addQuestion(UC7SentenceCompletionQuestionDTO question);
    void updateQuestion(UC7SentenceCompletionQuestionDTO question);
    void deleteQuestion(int chapterId, int questionId, boolean confirmed);
    List<UC7SentenceCompletionQuestionDTO> listQuestions(int chapterId);
    UC7SentenceCompletionQuestionDTO getQuestion(int questionId);
    boolean isSentenceCompletionEnabled(int chapterId);
}
