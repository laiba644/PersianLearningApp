package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public interface IUC9PersianTypingDAO extends IUC11PersianTypingReadDAO {

    List<UC9PersianTypingQuestionDTO> findPersianTypingQuestionsByChapterId(int chapterId);

    UC9PersianTypingQuestionDTO findPersianTypingQuestionById(int chapterId, int questionId);

    int insertPersianTypingQuestion(UC9PersianTypingQuestionDTO question);

    boolean updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question);

    boolean deletePersianTypingQuestion(int chapterId, int questionId);
}
