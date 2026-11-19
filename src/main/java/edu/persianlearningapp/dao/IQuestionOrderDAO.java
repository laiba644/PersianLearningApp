package edu.persianlearningapp.dao;
import java.util.List;
public interface IQuestionOrderDAO {
    List<Integer> findQuestionIdsInOrder(int chapterId);
    void saveQuestionOrder(int chapterId, List<Integer> questionIds);
}