package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IUC6VocabularyMatchingDAO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UC6MySQLVocabularyMatchingDAO implements IUC6VocabularyMatchingDAO {

    private static final String SQL_FIND_BY_CHAPTER =
            "SELECT question_id, chapter_id, prompt, display_order "
            + "FROM exercise_questions "
            + "WHERE chapter_id = ? AND exercise_type = 'VOCABULARY_MATCHING' "
            + "ORDER BY display_order";

    private static final String SQL_FIND_BY_ID =
            "SELECT question_id, chapter_id, prompt, display_order "
            + "FROM exercise_questions "
            + "WHERE chapter_id = ? AND question_id = ? "
            + "AND exercise_type = 'VOCABULARY_MATCHING'";

    private static final String SQL_FIND_PAIRS =
            "SELECT pair_id, left_text, right_text, display_order "
            + "FROM matching_pairs "
            + "WHERE question_id = ? "
            + "ORDER BY display_order";

    private static final String SQL_NEXT_ORDER =
            "SELECT COALESCE(MAX(display_order), 0) + 1 "
            + "FROM exercise_questions WHERE chapter_id = ?";

    private static final String SQL_INSERT_QUESTION =
            "INSERT INTO exercise_questions "
            + "(chapter_id, exercise_type, prompt, display_order) "
            + "VALUES (?, 'VOCABULARY_MATCHING', ?, ?)";

    private static final String SQL_INSERT_PAIR =
            "INSERT INTO matching_pairs "
            + "(question_id, left_text, right_text, display_order) "
            + "VALUES (?, ?, ?, ?)";

    private static final String SQL_UPDATE_QUESTION =
            "UPDATE exercise_questions SET prompt = ? "
            + "WHERE question_id = ? AND chapter_id = ? "
            + "AND exercise_type = 'VOCABULARY_MATCHING'";

    private static final String SQL_DELETE_PAIRS =
            "DELETE FROM matching_pairs WHERE question_id = ?";

    private static final String SQL_DELETE_QUESTION =
            "DELETE FROM exercise_questions "
            + "WHERE question_id = ? AND chapter_id = ? "
            + "AND exercise_type = 'VOCABULARY_MATCHING'";

    @Override
    public List<UC6VocabularyMatchingQuestionDTO> findVocabularyMatchingByChapterId(
            int chapterId) {
        List<UC6VocabularyMatchingQuestionDTO> results =
                new ArrayList<UC6VocabularyMatchingQuestionDTO>();
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement statement =
                    connection.prepareStatement(SQL_FIND_BY_CHAPTER)) {
                statement.setInt(1, chapterId);
                try (ResultSet rows = statement.executeQuery()) {
                    while (rows.next()) {
                        results.add(readQuestion(rows));
                    }
                }
            }
            for (UC6VocabularyMatchingQuestionDTO question : results) {
                question.setPairs(loadPairs(connection, question.getQuestionId()));
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to load vocabulary matching questions for chapter "
                    + chapterId, e);
        }
        return results;
    }

    @Override
    public UC6VocabularyMatchingQuestionDTO findVocabularyMatchingById(
            int chapterId, int questionId) {
        try {
            Connection connection = DatabaseConnection.open();
            UC6VocabularyMatchingQuestionDTO question = null;
            try (PreparedStatement statement =
                    connection.prepareStatement(SQL_FIND_BY_ID)) {
                statement.setInt(1, chapterId);
                statement.setInt(2, questionId);
                try (ResultSet rows = statement.executeQuery()) {
                    if (rows.next()) {
                        question = readQuestion(rows);
                    }
                }
            }
            if (question != null) {
                question.setPairs(loadPairs(connection, questionId));
            }
            return question;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to load vocabulary matching question id="
                    + questionId, e);
        }
    }

    @Override
    public int insertVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
        try {
            Connection connection = DatabaseConnection.open();
            return inTransaction(connection, () -> {
                MySQLQuestionOrderDAO.lockChapter(connection, question.getChapterId());
                int order = nextDisplayOrder(connection, question.getChapterId());
                int questionId = insertQuestionRow(connection, question, order);
                insertPairs(connection, questionId, question.getPairs());
                question.setQuestionId(questionId);
                question.setDisplayOrder(order);
                return questionId;
            });
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to insert vocabulary matching question.", e);
        }
    }

    @Override
    public boolean updateVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
        try {
            Connection connection = DatabaseConnection.open();
            return inTransaction(connection, () -> {
                MySQLQuestionOrderDAO.lockChapter(connection, question.getChapterId());
                int changed;
                try (PreparedStatement statement =
                        connection.prepareStatement(SQL_UPDATE_QUESTION)) {
                    statement.setString(1, question.getPrompt());
                    statement.setInt(2, question.getQuestionId());
                    statement.setInt(3, question.getChapterId());
                    changed = statement.executeUpdate();
                }
                if (changed == 0) {
                    return false;
                }
                try (PreparedStatement statement =
                        connection.prepareStatement(SQL_DELETE_PAIRS)) {
                    statement.setInt(1, question.getQuestionId());
                    statement.executeUpdate();
                }
                insertPairs(connection, question.getQuestionId(),
                        question.getPairs());
                return true;
            });
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to update vocabulary matching question id="
                    + question.getQuestionId(), e);
        }
    }

    @Override
    public boolean deleteVocabularyMatching(int chapterId, int questionId) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement statement =
                    connection.prepareStatement(SQL_DELETE_QUESTION)) {
                statement.setInt(1, questionId);
                statement.setInt(2, chapterId);
                return statement.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to delete vocabulary matching question id="
                    + questionId, e);
        }
    }

    private UC6VocabularyMatchingQuestionDTO readQuestion(ResultSet rows)
            throws SQLException {
        return new UC6VocabularyMatchingQuestionDTO(
                rows.getInt("question_id"),
                rows.getInt("chapter_id"),
                rows.getString("prompt"),
                rows.getInt("display_order"));
    }

    private List<UC6MatchingPairDTO> loadPairs(Connection connection, int questionId)
            throws SQLException {
        List<UC6MatchingPairDTO> pairs = new ArrayList<UC6MatchingPairDTO>();
        try (PreparedStatement statement =
                connection.prepareStatement(SQL_FIND_PAIRS)) {
            statement.setInt(1, questionId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    pairs.add(new UC6MatchingPairDTO(
                            rows.getInt("pair_id"),
                            rows.getString("left_text"),
                            rows.getString("right_text"),
                            rows.getInt("display_order")));
                }
            }
        }
        return pairs;
    }

    private int nextDisplayOrder(Connection connection, int chapterId)
            throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement(SQL_NEXT_ORDER)) {
            statement.setInt(1, chapterId);
            try (ResultSet rows = statement.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private int insertQuestionRow(Connection connection,
            UC6VocabularyMatchingQuestionDTO question, int order)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                SQL_INSERT_QUESTION, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, question.getChapterId());
            statement.setString(2, question.getPrompt());
            statement.setInt(3, order);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException(
                "Insert succeeded but no generated key was returned.");
    }

    private void insertPairs(Connection connection, int questionId,
            List<UC6MatchingPairDTO> pairs) throws SQLException {
        try (PreparedStatement statement =
                connection.prepareStatement(SQL_INSERT_PAIR)) {
            int position = 1;
            for (UC6MatchingPairDTO pair : pairs) {
                statement.setInt(1, questionId);
                statement.setString(2, pair.getLeftText());
                statement.setString(3, pair.getRightText());
                statement.setInt(4, position++);
                statement.executeUpdate();
            }
        }
    }

    private <T> T inTransaction(Connection connection, SqlWork<T> work) throws SQLException {
        if (!connection.getAutoCommit()) {
            return work.run(); // The outer chapter transaction owns the commit.
        }

        connection.setAutoCommit(false);
        boolean transactionFinished = false;
        Throwable failure = null;
        try {
            T result = work.run();
            connection.commit();
            transactionFinished = true;
            return result;
        } catch (SQLException | RuntimeException | Error e) {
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
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T run() throws SQLException;
    }

    private void closeFailedConnection(Connection connection, Throwable originalError) {
        try {
            connection.close();
        } catch (SQLException closeError) {
            originalError.addSuppressed(closeError);
        }
    }
}
