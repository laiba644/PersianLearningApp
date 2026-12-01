package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public interface IUC9PersianTypingBO {
    boolean isPersianTypingEnabled(int chapterId);

    List<UC9PersianTypingQuestionDTO> listQuestions(int chapterId);

    UC9PersianTypingQuestionDTO getQuestion(int chapterId, int questionId);

    int addQuestion(UC9PersianTypingQuestionDTO question);

    void updateQuestion(UC9PersianTypingQuestionDTO question);

    void deleteQuestion(int chapterId, int questionId, boolean confirmed);
}
