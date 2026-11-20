package edu.persianlearningapp.dao;

import edu.persianlearningapp.DTO.UC5MultipleChoiceQuestion;
import java.util.List;

public interface IUC5MultipleChoiceDAO {
    int insertQuestion(UC5MultipleChoiceQuestion question);
    List<UC5MultipleChoiceQuestion> findQuestionsByChapterId(int chapterId);
    UC5MultipleChoiceQuestion findQuestionById(int chapterId, int questionId);
    boolean updateQuestion(UC5MultipleChoiceQuestion question);
    boolean deleteQuestion(int chapterId, int questionId);
}