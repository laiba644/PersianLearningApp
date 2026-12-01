
package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IUC7SentenceCompletionDAO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class UC7MySQLSentenceCompletionDAO
        implements IUC7SentenceCompletionDAO {

    private static final String SQL_FIND_BY_CHAPTER =
            "SELECT q.question_id, q.chapter_id, q.prompt, "
            + "q.display_order, m.model_answer "
            + "FROM exercise_questions q "
            + "INNER JOIN question_model_answers m "
            + "ON q.question_id = m.question_id "
            + "WHERE q.chapter_id = ? "
            + "AND q.exercise_type = 'SENTENCE_COMPLETION' "
            + "ORDER BY q.display_order";

    private static final String SQL_FIND_BY_ID =
            "SELECT q.question_id, q.chapter_id, q.prompt, "
            + "q.display_order, m.model_answer "
            + "FROM exercise_questions q "
            + "INNER JOIN question_model_answers m "
            + "ON q.question_id = m.question_id "
            + "WHERE q.question_id = ? "
            + "AND q.exercise_type = 'SENTENCE_COMPLETION'";

    private static final String SQL_FIND_ALTERNATIVES =
            "SELECT alternative_id, question_id, answer_text, display_order "
            + "FROM question_alternatives "
            + "WHERE question_id = ? "
            + "ORDER BY display_order";

    private static final String SQL_INSERT_QUESTION =
            "INSERT INTO exercise_questions "
            + "(chapter_id, exercise_type, prompt, display_order) "
            + "VALUES (?, 'SENTENCE_COMPLETION', ?, ?)";

    private static final String SQL_INSERT_MODEL =
            "INSERT INTO question_model_answers "
            + "(question_id, model_answer) VALUES (?, ?)";

    private static final String SQL_INSERT_ALTERNATIVE =
            "INSERT INTO question_alternatives "
            + "(question_id, answer_text, display_order) "
            + "VALUES (?, ?, ?)";

    private static final String SQL_UPDATE_QUESTION =
            "UPDATE exercise_questions "
            + "SET prompt = ?, display_order = ? "
            + "WHERE question_id = ? AND chapter_id = ? "
            + "AND exercise_type = 'SENTENCE_COMPLETION'";

    private static final String SQL_UPDATE_MODEL =
            "UPDATE question_model_answers "
            + "SET model_answer = ? WHERE question_id = ?";

    private static final String SQL_DELETE_ALTERNATIVES =
            "DELETE FROM question_alternatives WHERE question_id = ?";

    private static final String SQL_INSERT_MODEL_IF_MISSING =
            "INSERT INTO question_model_answers "
            + "(question_id, model_answer) VALUES (?, ?)";

    private static final String SQL_DELETE_QUESTION =
            "DELETE FROM exercise_questions "
            + "WHERE question_id = ? AND chapter_id = ? "
            + "AND exercise_type = 'SENTENCE_COMPLETION'";
    private static final String SQL_GET_NEXT_DISPLAY_ORDER =
            "SELECT COALESCE(MAX(display_order), 0) + 1 "
            + "FROM exercise_questions "
            + "WHERE chapter_id = ?";
    
    private static final String SQL_CHECK_QUESTION_EXISTS =
            "SELECT question_id FROM exercise_questions "
            + "WHERE question_id = ? AND chapter_id = ? "
            + "AND exercise_type = 'SENTENCE_COMPLETION'";

    @Override
    public List<UC7SentenceCompletionQuestionDTO> findByChapterId(
            int chapterId) {

        List<UC7SentenceCompletionQuestionDTO> questions =
                new ArrayList<UC7SentenceCompletionQuestionDTO>();

        try {
            Connection connection = DatabaseConnection.open();

            try (PreparedStatement statement =
                    connection.prepareStatement(SQL_FIND_BY_CHAPTER)) {

                statement.setInt(1, chapterId);

                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        UC7SentenceCompletionQuestionDTO question =
                                mapQuestion(results);

                        question.setAlternatives(
                                findAlternatives(connection,
                                        question.getQuestionId()));

                        questions.add(question);
                    }
                }
            }

            return questions;

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not load sentence-completion questions.", e);
        }
    }

    @Override
    public UC7SentenceCompletionQuestionDTO findSentenceCompletionById(int questionId) {

        try {
            Connection connection = DatabaseConnection.open();

            try (PreparedStatement statement =
                    connection.prepareStatement(SQL_FIND_BY_ID)) {

                statement.setInt(1, questionId);

                try (ResultSet results = statement.executeQuery()) {
                    if (!results.next()) {
                        return null;
                    }

                    UC7SentenceCompletionQuestionDTO question =
                            mapQuestion(results);

                    question.setAlternatives(
                            findAlternatives(connection, questionId));

                    return question;
                }
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not load sentence-completion question.", e);
        }
    }

    @Override
    public int insert(UC7SentenceCompletionQuestionDTO question) {

        if (question == null) {
            throw new DataAccessException("Question is missing.", null);
        }

        try {
            Connection connection = DatabaseConnection.open();

            return executeInTransaction(connection, () -> {
                int questionId;

                try (PreparedStatement statement =
                        connection.prepareStatement(
                                SQL_INSERT_QUESTION,
                                Statement.RETURN_GENERATED_KEYS)) {

                    statement.setInt(1, question.getChapterId());
                    statement.setString(
                            2, question.getIncompleteSentence());
                    int nextDisplayOrder = getNextDisplayOrder(
                            connection,
                            question.getChapterId()
                    );

                    statement.setInt(3, nextDisplayOrder);

                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException(
                                    "Question ID was not generated.");
                        }

                        questionId = keys.getInt(1);
                    }
                }

                insertModelAnswer(connection, questionId,
                        question.getModelCompletion());

                insertAlternatives(connection, questionId,
                        question.getAlternatives());

                return questionId;
            });

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not insert sentence-completion question.", e);
        }
    }

    @Override
    public boolean update(UC7SentenceCompletionQuestionDTO question) {

        if (question == null) {
            throw new DataAccessException("Question is missing.", null);
        }

        try {
            Connection connection = DatabaseConnection.open();

            return executeInTransaction(connection, () -> {

                int updatedRows;

                try (PreparedStatement statement =
                        connection.prepareStatement(SQL_UPDATE_QUESTION)) {

                    statement.setString(
                            1, question.getIncompleteSentence());
                    statement.setInt(2, question.getDisplayOrder());
                    statement.setInt(3, question.getQuestionId());
                    statement.setInt(4, question.getChapterId());

                    updatedRows = statement.executeUpdate();
                }

                if (updatedRows == 0) {

                    try (PreparedStatement checkStatement =
                            connection.prepareStatement(SQL_CHECK_QUESTION_EXISTS)) {

                        checkStatement.setInt(1, question.getQuestionId());
                        checkStatement.setInt(2, question.getChapterId());

                        try (ResultSet results = checkStatement.executeQuery()) {
                            if (!results.next()) {
                                return false;
                            }
                        }
                    }
                }

                updateModelAnswer(connection,
                        question.getQuestionId(),
                        question.getModelCompletion());

                try (PreparedStatement statement =
                        connection.prepareStatement(
                                SQL_DELETE_ALTERNATIVES)) {

                    statement.setInt(1, question.getQuestionId());
                    statement.executeUpdate();
                }

                insertAlternatives(connection,
                        question.getQuestionId(),
                        question.getAlternatives());

                return true;
            });

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not update sentence-completion question.", e);
        }
    }

    @Override
    public boolean deleteSentenceCompletion(int chapterId, int questionId) {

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
                    "Could not delete sentence-completion question.", e);
        }
    }

    private UC7SentenceCompletionQuestionDTO mapQuestion(
            ResultSet results) throws SQLException {

        return new UC7SentenceCompletionQuestionDTO(
                results.getInt("question_id"),
                results.getInt("chapter_id"),
                results.getString("prompt"),
                results.getString("model_answer"),
                results.getInt("display_order"));
    }

    private List<UC7UC8AcceptedAlternative> findAlternatives(
            Connection connection, int questionId) throws SQLException {

        List<UC7UC8AcceptedAlternative> alternatives =
                new ArrayList<UC7UC8AcceptedAlternative>();

        try (PreparedStatement statement =
                connection.prepareStatement(SQL_FIND_ALTERNATIVES)) {

            statement.setInt(1, questionId);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    alternatives.add(new UC7UC8AcceptedAlternative(
                            results.getInt("alternative_id"),
                            results.getInt("question_id"),
                            results.getString("answer_text"),
                            results.getInt("display_order")));
                }
            }
        }

        return alternatives;
    }

    private void insertModelAnswer(
            Connection connection,
            int questionId,
            String modelAnswer) throws SQLException {

        try (PreparedStatement statement =
                connection.prepareStatement(SQL_INSERT_MODEL)) {

            statement.setInt(1, questionId);
            statement.setString(2, modelAnswer);
            statement.executeUpdate();
        }
    }

    private void updateModelAnswer(
            Connection connection,
            int questionId,
            String modelAnswer) throws SQLException {

        int updatedRows;

        try (PreparedStatement statement =
                connection.prepareStatement(SQL_UPDATE_MODEL)) {

            statement.setString(1, modelAnswer);
            statement.setInt(2, questionId);

            updatedRows = statement.executeUpdate();
        }

        if (updatedRows == 0) {
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            SQL_INSERT_MODEL_IF_MISSING)) {

                statement.setInt(1, questionId);
                statement.setString(2, modelAnswer);
                statement.executeUpdate();
            }
        }
    }
    
    private int getNextDisplayOrder(Connection connection, int chapterId) throws SQLException {

        try (PreparedStatement statement =
                connection.prepareStatement(SQL_GET_NEXT_DISPLAY_ORDER)) {

            statement.setInt(1, chapterId);

            try (ResultSet results = statement.executeQuery()) {

                if (results.next()) {
                    return results.getInt(1);
                }
            }
        }

        throw new SQLException("Could not determine question display order.");
    }

    private void insertAlternatives(
            Connection connection,
            int questionId,
            List<UC7UC8AcceptedAlternative> alternatives) throws SQLException {

        if (alternatives == null || alternatives.isEmpty()) {
            return;
        }

        try (PreparedStatement statement =
                connection.prepareStatement(SQL_INSERT_ALTERNATIVE)) {

            for (int index = 0; index < alternatives.size(); index++) {
                UC7UC8AcceptedAlternative alternative = alternatives.get(index);

                statement.setInt(1, questionId);
                statement.setString(2, alternative.getAnswerText());
                statement.setInt(3, index + 1);

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private <T> T executeInTransaction(
            Connection connection,
            TransactionWork<T> work) throws SQLException {

        if (!connection.getAutoCommit()) {
            throw new SQLException(
                    "Another transaction is already active.");
        }

        connection.setAutoCommit(false);

        boolean transactionFinished = false;
        Throwable failure = null;

        try {
            T result = work.execute();

            connection.commit();
            transactionFinished = true;

            return result;

        } catch (SQLException | RuntimeException e) {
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

    private void closeAfterFailure(
            Connection connection, Throwable error) {

        try {
            connection.close();
        } catch (SQLException closeError) {
            error.addSuppressed(closeError);
        }
    }

    private interface TransactionWork<T> {
        T execute() throws SQLException;
    }
}
