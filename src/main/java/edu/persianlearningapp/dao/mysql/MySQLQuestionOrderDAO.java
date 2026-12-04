package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IQuestionOrderDAO;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class MySQLQuestionOrderDAO implements IQuestionOrderDAO {
    private static final String FIND_ORDER = "SELECT question_id, display_order FROM exercise_questions WHERE chapter_id = ? ORDER BY display_order";
    private static final String LOCK_CHAPTER = "SELECT chapter_id FROM chapters WHERE chapter_id = ? FOR UPDATE";
    private static final String LOCK_QUESTIONS = "SELECT question_id, display_order FROM exercise_questions WHERE chapter_id = ? ORDER BY display_order FOR UPDATE";
    private static final String UPDATE_ORDER = "UPDATE exercise_questions SET display_order = ? WHERE question_id = ? AND chapter_id = ?";

    @Override
    public List<Integer> findQuestionIdsInOrder(int chapterId) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement statement = connection.prepareStatement(FIND_ORDER)) {
                statement.setInt(1, chapterId);
                try (ResultSet results = statement.executeQuery()) {
                    List<Integer> questionIds = new ArrayList<Integer>();
                    while (results.next()) {
                        questionIds.add(results.getInt("question_id"));
                    }
                    return questionIds;
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load question order.", e);
        }
    }

    @Override
    public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
        if (questionIds == null) {
            throw new DataAccessException("Question order is missing.", null);
        }
        List<Integer> newOrder = new ArrayList<Integer>(questionIds);
        try {
            Connection connection = DatabaseConnection.open();
            if (connection.getAutoCommit()) {
                saveInOwnTransaction(connection, chapterId, newOrder);
            } else {
                // The caller owns this transaction and must commit or roll back.
                replaceOrder(connection, chapterId, newOrder);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not save question order: " + e.getMessage(), e);
        }
    }

    private void saveInOwnTransaction(Connection connection, int chapterId, List<Integer> newOrder)
            throws SQLException {
        connection.setAutoCommit(false);
        boolean transactionFinished = false;
        Throwable failure = null;
        try {
            replaceOrder(connection, chapterId, newOrder);
            connection.commit();
            transactionFinished = true;
        } catch (SQLException | RuntimeException | Error e) {
            failure = e;
            try {
                connection.rollback();
                transactionFinished = true;
            } catch (SQLException rollbackError) {
                e.addSuppressed(rollbackError);
                closeAfterFailure(connection, e);
            }
            throw e;
        } finally {
            if (transactionFinished) {
                try {
                    connection.setAutoCommit(true);
                } catch (SQLException resetError) {
                    closeAfterFailure(connection, resetError);
                    if (failure != null) {
                        failure.addSuppressed(resetError);
                    } else {
                        throw resetError;
                    }
                }
            }
        }
    }

    private void replaceOrder(Connection connection, int chapterId, List<Integer> newOrder)
            throws SQLException {
        lockChapter(connection, chapterId);
        List<Integer> savedIds = lockQuestionIds(connection, chapterId);
        requireSameQuestions(savedIds, newOrder);
        writeOrder(connection, chapterId, newOrder);
    }

    static void lockChapter(Connection connection, int chapterId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_CHAPTER)) {
            statement.setInt(1, chapterId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new SQLException("The chapter no longer exists.");
                }
            }
        }
    }

    static List<Integer> lockQuestionIds(Connection connection, int chapterId) throws SQLException {
        List<Integer> questionIds = new ArrayList<Integer>();
        try (PreparedStatement statement = connection.prepareStatement(LOCK_QUESTIONS)) {
            statement.setInt(1, chapterId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    if (results.getInt("display_order") <= 0) {
                        throw new SQLException("Saved question positions must be positive.");
                    }
                    questionIds.add(results.getInt("question_id"));
                }
            }
        }
        return questionIds;
    }

    private void requireSameQuestions(List<Integer> savedIds, List<Integer> newOrder) throws SQLException {
        HashSet<Integer> uniqueIds = new HashSet<Integer>(newOrder);
        if (uniqueIds.size() != newOrder.size() || !uniqueIds.equals(new HashSet<Integer>(savedIds))) {
            throw new SQLException("The chapter questions changed. Reload the question list.");
        }
    }

    static void writeOrder(Connection connection, int chapterId, List<Integer> questionIds) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(UPDATE_ORDER)) {
            for (int index = 0; index < questionIds.size(); index++) {
                updatePosition(statement, chapterId, questionIds.get(index), -(index + 1));
            }
            for (int index = 0; index < questionIds.size(); index++) {
                updatePosition(statement, chapterId, questionIds.get(index), index + 1);
            }
        }
    }

    private static void updatePosition(PreparedStatement statement, int chapterId, int questionId, int position) throws SQLException {
        statement.setInt(1, position);
        statement.setInt(2, questionId);
        statement.setInt(3, chapterId);
        if (statement.executeUpdate() != 1) {
            throw new SQLException("A question could not be reordered.");
        }
    }

    private void closeAfterFailure(Connection connection, Throwable error) {
        try {
            connection.close();
        } catch (SQLException closeError) {
            error.addSuppressed(closeError);
        }
    }
}
