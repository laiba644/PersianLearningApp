package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IUC5MultipleChoiceDAO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import java.util.List;

public class UC5MySQLMultipleChoiceDAO implements IUC5MultipleChoiceDAO {
    private static final String SELECT_QUESTIONS ="SELECT q.question_id, q.chapter_id, q.prompt, q.display_order AS question_order, "+ "o.option_id, o.option_text, o.display_order AS option_order, o.is_correct " + "FROM exercise_questions q "+ "LEFT JOIN question_options o ON o.question_id = q.question_id "+ "WHERE q.chapter_id = ? AND q.exercise_type = 'MULTIPLE_CHOICE'";
    private static final String FIND_ALL =SELECT_QUESTIONS + " ORDER BY q.display_order, q.question_id, o.display_order";
    private static final String FIND_ONE =SELECT_QUESTIONS + " AND q.question_id = ? ORDER BY o.display_order";
    private static final String DELETE_QUESTION ="DELETE FROM exercise_questions " + "WHERE chapter_id = ? AND question_id = ? "+ "AND exercise_type = 'MULTIPLE_CHOICE'";
    private static final String LOCK_CHAPTER = "SELECT chapter_id FROM chapters WHERE chapter_id = ? FOR UPDATE";
    private static final String INSERT_QUESTION = "INSERT INTO exercise_questions (chapter_id, exercise_type, prompt, display_order) VALUES (?, 'MULTIPLE_CHOICE', ?, ?)";
    private static final String INSERT_OPTION = "INSERT INTO question_options (question_id, option_text, display_order, is_correct) VALUES (?, ?, ?, ?)";
    private static final String LOCK_QUESTION = "SELECT question_id FROM exercise_questions WHERE chapter_id = ? AND question_id = ? AND exercise_type = 'MULTIPLE_CHOICE' FOR UPDATE";
    private static final String UPDATE_PROMPT = "UPDATE exercise_questions SET prompt = ? WHERE chapter_id = ? AND question_id = ? AND exercise_type = 'MULTIPLE_CHOICE'";
    private static final String LOCK_OPTIONS = "SELECT option_id, display_order FROM question_options WHERE question_id = ? FOR UPDATE";
    private static final String TEMPORARY_OPTION_ORDER = "UPDATE question_options SET display_order = -display_order WHERE question_id = ?";
    private static final String UPDATE_OPTION = "UPDATE question_options SET option_text = ?, display_order = ?, is_correct = ? WHERE question_id = ? AND option_id = ?";
    private static final String DELETE_OPTION = "DELETE FROM question_options WHERE question_id = ? AND option_id = ?";
    private static final String FIND_LAST_ORDER = "SELECT display_order FROM exercise_questions WHERE chapter_id = ? ORDER BY display_order DESC LIMIT 1 FOR UPDATE";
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
                boolean found = lockExistingQuestion(connection, question);
                if (found) {
                    updateQuestionData(connection, question);
                }
                connection.commit();
                transactionFinished = true;
                return found;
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
            throw new DataAccessException("Could not update the MCQ question.", e);
        }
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
            int displayOrder = question.getDisplayOrder();
            if (displayOrder == 0) {
            displayOrder = findNextQuestionOrder(connection, question.getChapterId());
            }
            statement.setInt(3, displayOrder);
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
    private boolean lockExistingQuestion(Connection connection, UC5MultipleChoiceQuestionDTO question) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_QUESTION)) {
            statement.setInt(1, question.getChapterId());
            statement.setInt(2, question.getQuestionId());

            try (ResultSet results = statement.executeQuery()) {
                return results.next();
            }
        }
    }

    private Set<Short> loadSavedOptionIds(Connection connection, int questionId) throws SQLException {
        Set<Short> savedIds = new HashSet<Short>();

        try (PreparedStatement statement = connection.prepareStatement(LOCK_OPTIONS)) {
            statement.setInt(1, questionId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    if (results.getShort("display_order") <= 0) {
                        throw new SQLException("Saved option positions must be positive.");
                    }

                    savedIds.add(results.getShort("option_id"));
                }
            }
        }

        return savedIds;
    }
    private void updateQuestionData(Connection connection, UC5MultipleChoiceQuestionDTO question) throws SQLException {
        int questionId = question.getQuestionId();
        Set<Short> savedIds = loadSavedOptionIds(connection, questionId);
        Set<Short> retainedIds = new HashSet<Short>();
        Set<Short> positions = new HashSet<Short>();
        for (UC5AnswerOptionDTO option : question.getOptions()) {
            if (option == null) {
                throw new SQLException("An answer option is missing.");
            }
            short optionId = option.getOptionId();
            short position = option.getDisplayOrder();
            if (position <= 0 || !positions.add(position)) {
                throw new SQLException("Option positions must be positive and unique.");
            }
            if (optionId < 0) {
                throw new SQLException("An option ID cannot be negative.");
            }
            if (optionId > 0) {
                if (!savedIds.contains(optionId) || !retainedIds.add(optionId)) {
                    throw new SQLException("An option ID is duplicated or does not belong to this question.");
                }
            }
        }
        try (PreparedStatement statement = connection.prepareStatement(UPDATE_PROMPT)) {
            statement.setString(1, question.getPrompt());
            statement.setInt(2, question.getChapterId());
            statement.setInt(3, questionId);
            statement.executeUpdate();
        }
        try (PreparedStatement statement = connection.prepareStatement(TEMPORARY_OPTION_ORDER)) {
            statement.setInt(1, questionId);
            statement.executeUpdate();
        }
        try (PreparedStatement statement = connection.prepareStatement(DELETE_OPTION)) {
            for (short savedId : savedIds) {
                if (!retainedIds.contains(savedId)) {
                    statement.setInt(1, questionId);
                    statement.setShort(2, savedId);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("An old answer option could not be deleted.");
                    }
                }
            }
        }
        List<UC5AnswerOptionDTO> newOptions = new ArrayList<UC5AnswerOptionDTO>();
        try (PreparedStatement statement = connection.prepareStatement(UPDATE_OPTION)) {
            for (UC5AnswerOptionDTO option : question.getOptions()) {
                if (option.getOptionId() == 0) {
                    newOptions.add(option);
                } else {
                    statement.setString(1, option.getOptionText());
                    statement.setShort(2, option.getDisplayOrder());
                    statement.setBoolean(3, option.isCorrect());
                    statement.setInt(4, questionId);
                    statement.setShort(5, option.getOptionId());
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("An answer option could not be updated.");
                    }
                }
            }
        }
        insertOptions(connection, questionId, newOptions);
    }
    private int findNextQuestionOrder(Connection connection, int chapterId) throws SQLException {
    	try (PreparedStatement statement = connection.prepareStatement(FIND_LAST_ORDER)) {
    	statement.setInt(1, chapterId);
    	try (ResultSet results = statement.executeQuery()) {
    	if (!results.next()) {
    	return 1;
    	}
    	int lastOrder = results.getInt("display_order");
    	if (lastOrder <= 0 || lastOrder == Integer.MAX_VALUE) {
    	throw new SQLException("A new question position could not be assigned.");
    	}
    	return lastOrder + 1;
    	}
    	}
    	}
}