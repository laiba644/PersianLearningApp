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
import java.sql.Statement;
import java.util.List;

public class UC5MySQLMultipleChoiceDAO implements IUC5MultipleChoiceDAO {
    private static final String SELECT_QUESTIONS ="SELECT q.question_id, q.chapter_id, q.prompt, q.display_order AS question_order, "+ "o.option_id, o.option_text, o.display_order AS option_order, o.is_correct " + "FROM exercise_questions q "+ "LEFT JOIN question_options o ON o.question_id = q.question_id "+ "WHERE q.chapter_id = ? AND q.exercise_type = 'MULTIPLE_CHOICE'";
    private static final String FIND_ALL =SELECT_QUESTIONS + " ORDER BY q.display_order, q.question_id, o.display_order";
    private static final String FIND_ONE =SELECT_QUESTIONS + " AND q.question_id = ? ORDER BY o.display_order";
    private static final String DELETE_QUESTION ="DELETE FROM exercise_questions " + "WHERE chapter_id = ? AND question_id = ? "+ "AND exercise_type = 'MULTIPLE_CHOICE'";
    private static final String LOCK_CHAPTER = "SELECT chapter_id FROM chapters WHERE chapter_id = ? FOR UPDATE";
    private static final String INSERT_QUESTION = "INSERT INTO exercise_questions (chapter_id, exercise_type, prompt, display_order) VALUES (?, 'MULTIPLE_CHOICE', ?, ?)";
    private static final String INSERT_OPTION = "INSERT INTO question_options (question_id, option_text, display_order, is_correct) VALUES (?, ?, ?, ?)";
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
        try {
            Connection connection = DatabaseConnection.open();
            if (!connection.getAutoCommit()) {
                throw new SQLException("Another transaction is already active.");
            }
            connection.setAutoCommit(false);
            boolean transactionFinished = false;
            Throwable failure = null;
            try {
                lockChapter(connection, question.getChapterId());
                int questionId = insertQuestionRow(connection, question);
                insertOptions(connection, questionId, question.getOptions());
                connection.commit();
                transactionFinished = true;
                return questionId;
            } catch (SQLException | RuntimeException e) {
                failure = e;
                try {
                    connection.rollback();
                    transactionFinished = true;
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                    closeFailedConnection(connection, e);
                }
                throw e;
            } finally {
                if (transactionFinished) {
                    try {
                        connection.setAutoCommit(true);
                    } catch (SQLException resetError) {
                        closeFailedConnection(connection, resetError);

                        if (failure != null) {
                            failure.addSuppressed(resetError);
                        } else {
                            throw resetError;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the MCQ question.", e);
        }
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
    private void lockChapter(Connection connection, int chapterId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_CHAPTER)) {
            statement.setInt(1, chapterId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("The selected chapter does not exist.");
                }
            }
        }
    }
    private int insertQuestionRow(Connection connection, UC5MultipleChoiceQuestionDTO question) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_QUESTION, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, question.getChapterId());
            statement.setString(2, question.getPrompt());
            statement.setInt(3, question.getDisplayOrder());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The question was not inserted.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("The database did not return the question ID.");
            }
        }
    }
    private void insertOptions(Connection connection, int questionId, List<UC5AnswerOptionDTO> options) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_OPTION)) {
            for (UC5AnswerOptionDTO option : options) {
                statement.setInt(1, questionId);
                statement.setString(2, option.getOptionText());
                statement.setShort(3, option.getDisplayOrder());
                statement.setBoolean(4, option.isCorrect());
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("An answer option was not inserted.");
                }
            }
        }
    }
    private void closeFailedConnection(Connection connection, Throwable originalError) {
        try {
            connection.close();
        } catch (SQLException closeError) {
            originalError.addSuppressed(closeError);
        }
    }
}