package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IUC5MultipleChoiceDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UC5MySQLMultipleChoiceDAO implements IUC5MultipleChoiceDAO {
    private static final String SELECT_QUESTIONS ="SELECT q.question_id, q.chapter_id, q.prompt, q.display_order AS question_order, "+ "o.option_id, o.option_text, o.display_order AS option_order, o.is_correct " + "FROM exercise_questions q "+ "LEFT JOIN question_options o ON o.question_id = q.question_id "+ "WHERE q.chapter_id = ? AND q.exercise_type = 'MULTIPLE_CHOICE'";
    private static final String FIND_ALL =SELECT_QUESTIONS + " ORDER BY q.display_order, q.question_id, o.display_order";
    private static final String FIND_ONE =SELECT_QUESTIONS + " AND q.question_id = ? ORDER BY o.display_order";
    private static final String DELETE_QUESTION ="DELETE FROM exercise_questions " + "WHERE chapter_id = ? AND question_id = ? "+ "AND exercise_type = 'MULTIPLE_CHOICE'";
    @Override
    public List<UC5MultipleChoiceQuestionDTO> findQuestionsByChapterId(int chapterId) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement statement = connection.prepareStatement(FIND_ALL)) {
                statement.setInt(1, chapterId);
                try (ResultSet results = statement.executeQuery()) {
                    return readQuestions(results);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load MCQ questions.", e);
        }
    }
    @Override
    public UC5MultipleChoiceQuestionDTO findQuestionById(int chapterId, int questionId) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement statement = connection.prepareStatement(FIND_ONE)) {
                statement.setInt(1, chapterId);
                statement.setInt(2, questionId);
                try (ResultSet results = statement.executeQuery()) {
                    List<UC5MultipleChoiceQuestionDTO> questions = readQuestions(results);
                    if (questions.isEmpty()) {
                        return null;
                    }
                    return questions.get(0);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the MCQ question.", e);
        }
    }
    private List<UC5MultipleChoiceQuestionDTO> readQuestions(ResultSet results) throws SQLException {
        List<UC5MultipleChoiceQuestionDTO> questions = new ArrayList<UC5MultipleChoiceQuestionDTO>();
        UC5MultipleChoiceQuestionDTO currentQuestion = null;
        while (results.next()) {
            int questionId = results.getInt("question_id");
            if (currentQuestion == null || currentQuestion.getQuestionId() != questionId) {
                currentQuestion = new UC5MultipleChoiceQuestionDTO.Builder().questionId(questionId).chapterId(results.getInt("chapter_id")).prompt(results.getString("prompt")).displayOrder(results.getInt("question_order")).build();
                questions.add(currentQuestion);
            }
            short optionId = results.getShort("option_id");
            boolean optionMissing = results.wasNull();
            if (!optionMissing) {
                UC5AnswerOptionDTO option = new UC5AnswerOptionDTO(
                        optionId,
                        results.getString("option_text"),
                        results.getShort("option_order"),
                        results.getBoolean("is_correct"));
                currentQuestion.addOption(option);
            }
        }
        return questions;
    }
    @Override
    public int insertQuestion(UC5MultipleChoiceQuestionDTO question) {
        throw new UnsupportedOperationException("MCQ insert is not implemented yet.");
    }
    @Override
    public boolean updateQuestion(UC5MultipleChoiceQuestionDTO question) {
        throw new UnsupportedOperationException("MCQ update is not implemented yet.");
    }
    @Override
    public boolean deleteQuestion(int chapterId, int questionId) {
        try {
            Connection connection = DatabaseConnection.open();

            try (PreparedStatement statement = connection.prepareStatement(DELETE_QUESTION)) {
                statement.setInt(1, chapterId);
                statement.setInt(2, questionId);

                return statement.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not delete the MCQ question.", e);
        }
    }
}