package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
public interface IUC5MultipleChoiceBO {
    int createQuestion(UC5MultipleChoiceQuestionDTO question);
    List<UC5MultipleChoiceQuestionDTO> listQuestions(int chapterId);
    UC5MultipleChoiceQuestionDTO getQuestion(int chapterId, int questionId);
    void updateQuestion(UC5MultipleChoiceQuestionDTO question);
    void deleteQuestion(int chapterId, int questionId, boolean confirmed);
}