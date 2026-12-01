package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

public interface IUC5MultipleChoiceDAO {
    int insertQuestion(UC5MultipleChoiceQuestionDTO question);
    List<UC5MultipleChoiceQuestionDTO> findQuestionsByChapterId(int chapterId);
    UC5MultipleChoiceQuestionDTO findQuestionById(int chapterId, int questionId);
    boolean updateQuestion(UC5MultipleChoiceQuestionDTO question);
    boolean deleteQuestion(int chapterId, int questionId);
}