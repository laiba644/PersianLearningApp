
package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;

public interface IUC7SentenceCompletionDAO {

    // Retrieve all sentence-completion questions of a chapter.
    List<UC7SentenceCompletionQuestionDTO> findByChapterId(int chapterId);

    // Retrieve one question using its ID.
    UC7SentenceCompletionQuestionDTO findSentenceCompletionById(int questionId);
    // Save a new question and return its generated ID.
    int insert(UC7SentenceCompletionQuestionDTO question);

    // Update an existing question.
    boolean update(UC7SentenceCompletionQuestionDTO question);

    // Delete a question belonging to a specific chapter.
    boolean deleteSentenceCompletion(int chapterId, int questionId);
}
