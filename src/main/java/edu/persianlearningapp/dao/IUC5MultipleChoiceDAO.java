package edu.persianlearningapp.dao;

import edu.persianlearningapp.DTO.UC5MultipleChoiceQuestionDTO;
import java.util.List;

public interface IUC5MultipleChoiceDAO {
    int insertQuestion(UC5MultipleChoiceQuestionDTO question);
    List<UC5MultipleChoiceQuestionDTO> findQuestionsByChapterId(int chapterId);
    UC5MultipleChoiceQuestionDTO findQuestionById(int chapterId, int questionId);
    boolean updateQuestion(UC5MultipleChoiceQuestionDTO question);
    boolean deleteQuestion(int chapterId, int questionId);
}