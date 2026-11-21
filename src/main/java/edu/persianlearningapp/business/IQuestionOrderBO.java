package edu.persianlearningapp.business;

import java.util.List;

public interface IQuestionOrderBO {
    List<Integer> getQuestionOrder(int chapterId);
    void saveQuestionOrder(int chapterId, List<Integer> questionIds);
}
