package edu.persianlearningapp.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import edu.persianlearningapp.DTO.UC11PersianTypingReadDTO;
import edu.persianlearningapp.business.TextNormalizer;
import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IUC9PersianTypingDAO;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public final class UC9MySQLPersianTypingDAO implements IUC9PersianTypingDAO {

    private static final String FIND_QUESTIONS =
            "SELECT q.question_id, q.chapter_id, q.prompt, q.display_order AS question_order, "
            + "m.model_answer, a.alternative_id, a.answer_text, a.display_order AS alternative_order "
            + "FROM exercise_questions q "
            + "LEFT JOIN question_model_answers m ON m.question_id = q.question_id "
            + "LEFT JOIN question_alternatives a ON a.question_id = q.question_id "
            + "WHERE q.chapter_id = ? AND q.exercise_type = 'PERSIAN_TYPING'";
    private static final String READ_ORDER = " ORDER BY q.display_order, a.display_order";
    private static final String NEXT_ORDER =
            "SELECT COALESCE(MAX(display_order), 0) + 1 FROM exercise_questions WHERE chapter_id = ?";
    private static final String QUESTION_SCOPE =
            " WHERE chapter_id = ? AND question_id = ? AND exercise_type = 'PERSIAN_TYPING'";
    private static final String LOCK_QUESTION =
            "SELECT question_id FROM exercise_questions" + QUESTION_SCOPE + " FOR UPDATE";
    private static final String INSERT_QUESTION =
            "INSERT INTO exercise_questions (chapter_id, exercise_type, prompt, display_order) "
            + "VALUES (?, 'PERSIAN_TYPING', ?, ?)";
    private static final String UPDATE_QUESTION =
            "UPDATE exercise_questions SET prompt = ?" + QUESTION_SCOPE;
    private static final String DELETE_QUESTION = "DELETE FROM exercise_questions" + QUESTION_SCOPE;
    private static final String SAVE_MODEL =
            "INSERT INTO question_model_answers (question_id, model_answer) VALUES (?, ?) "
            + "ON DUPLICATE KEY UPDATE model_answer = ?";
    private static final String LOCK_ALTERNATIVES =
            "SELECT alternative_id, display_order FROM question_alternatives WHERE question_id = ? FOR UPDATE";
    private static final String DELETE_ALTERNATIVE =
            "DELETE FROM question_alternatives WHERE question_id = ? AND alternative_id = ?";
    private static final String PARK_ALTERNATIVE_ORDER =
            "UPDATE question_alternatives SET display_order = -display_order WHERE question_id = ?";
    private static final String INSERT_ALTERNATIVE =
            "INSERT INTO question_alternatives (answer_text, display_order, question_id) VALUES (?, ?, ?)";
    private static final String UPDATE_ALTERNATIVE =
            "UPDATE question_alternatives SET answer_text = ?, display_order = ? "
            + "WHERE question_id = ? AND alternative_id = ?";

    private final ConnectionSource connections;

    public UC9MySQLPersianTypingDAO() {
        this(DatabaseConnection::open);
    }

    UC9MySQLPersianTypingDAO(ConnectionSource connections) {
        this.connections = Objects.requireNonNull(connections);
    }

    @Override
    public List<UC9PersianTypingQuestionDTO> findPersianTypingQuestionsByChapterId(int chapterId) {
        return readQuestions(chapterId, null);
    }

    @Override
    public UC9PersianTypingQuestionDTO findPersianTypingQuestionById(int chapterId, int questionId) {
        List<UC9PersianTypingQuestionDTO> questions = readQuestions(chapterId, questionId);
        return questions.isEmpty() ? null : questions.get(0);
    }

    @Override
    public List<UC11PersianTypingReadDTO> findPersianTypingByChapterId(int chapterId) {
        List<UC11PersianTypingReadDTO> result = new ArrayList<>();
        for (UC9PersianTypingQuestionDTO question : findPersianTypingQuestionsByChapterId(chapterId)) {
            List<String> alternatives = new ArrayList<>();
            for (UC9AcceptedAlternativeDTO alternative : question.getAlternatives()) {
                alternatives.add(alternative.getAnswerText());
            }
            result.add(new UC11PersianTypingReadDTO(question.getQuestionId(), question.getChapterId(),
                    question.getPrompt(), question.getDisplayOrder(), question.getModelAnswer(), alternatives));
        }
        return result;
    }

    @Override
    public int insertPersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        requireQuestion(question);
        int chapterId = question.getChapterId();
        return inChapterTransaction(chapterId, "Could not insert Persian typing question.", connection -> {
            int questionId = insertQuestion(connection, question, nextOrder(connection, chapterId));
            saveModel(connection, questionId, question.getModelAnswer());
            saveAlternatives(connection, questionId, question.getAlternatives(), Collections.emptySet());
            return questionId;
        });
    }

    @Override
    public boolean updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        requireQuestion(question);
        int chapterId = question.getChapterId();
        int questionId = question.getQuestionId();
        return inChapterTransaction(chapterId, "Could not update Persian typing question.", connection -> {
            if (!lockQuestion(connection, chapterId, questionId)) {
                return false;
            }
            try (PreparedStatement statement = connection.prepareStatement(UPDATE_QUESTION)) {
                statement.setString(1, question.getPrompt());
                statement.setInt(2, chapterId);
                statement.setInt(3, questionId);
                statement.executeUpdate();
            }
            saveModel(connection, questionId, question.getModelAnswer());
            saveAlternatives(connection, questionId, question.getAlternatives(),
                    lockAlternativeIds(connection, questionId));
            return true;
        });
    }

    @Override
    public boolean deletePersianTypingQuestion(int chapterId, int questionId) {
        return inChapterTransaction(chapterId, "Could not delete Persian typing question.", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(DELETE_QUESTION)) {
                statement.setInt(1, chapterId);
                statement.setInt(2, questionId);
                if (statement.executeUpdate() != 1) {
                    return false;
                }
            }
            List<Integer> remaining = MySQLQuestionOrderDAO.lockQuestionIds(connection, chapterId);
            MySQLQuestionOrderDAO.writeOrder(connection, chapterId, remaining);
            return true;
        });
    }

    private List<UC9PersianTypingQuestionDTO> readQuestions(int chapterId, Integer questionId) {
        String sql = FIND_QUESTIONS + (questionId == null ? "" : " AND q.question_id = ?") + READ_ORDER;
        try {
            Connection connection = connections.open();
            synchronized (connection) {
                requireAutoCommit(connection);
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setInt(1, chapterId);
                    if (questionId != null) {
                        statement.setInt(2, questionId);
                    }
                    try (ResultSet rows = statement.executeQuery()) {
                        return readQuestionRows(rows);
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load Persian typing questions. " + e.getMessage(), e);
        }
    }

    private List<UC9PersianTypingQuestionDTO> readQuestionRows(ResultSet rows) throws SQLException {
        List<UC9PersianTypingQuestionDTO> questions = new ArrayList<>();
        UC9PersianTypingQuestionDTO question = null;
        List<UC9AcceptedAlternativeDTO> alternatives = new ArrayList<>();
        while (rows.next()) {
            int questionId = rows.getInt("question_id");
            if (question == null || question.getQuestionId() != questionId) {
                if (question != null) {
                    question.setAlternatives(alternatives);
                    alternatives = new ArrayList<>();
                }
                String modelAnswer = rows.getString("model_answer");
                if (TextNormalizer.normalize(modelAnswer).isEmpty()) {
                    throw new SQLException("Question " + questionId + " has a missing or blank model answer.");
                }
                question = new UC9PersianTypingQuestionDTO(questionId, rows.getInt("chapter_id"),
                        rows.getString("prompt"), modelAnswer, rows.getInt("question_order"));
                questions.add(question);
            }
            int alternativeId = rows.getInt("alternative_id");
            if (!rows.wasNull()) {
                alternatives.add(new UC9AcceptedAlternativeDTO(alternativeId, questionId,
                        rows.getString("answer_text"), rows.getInt("alternative_order")));
            }
        }
        if (question != null) {
            question.setAlternatives(alternatives);
        }
        return questions;
    }

    private int nextOrder(Connection connection, int chapterId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(NEXT_ORDER)) {
            statement.setInt(1, chapterId);
            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getInt(1);
                }
            }
        }
        throw new SQLException("Could not determine the next chapter question position.");
    }

    private int insertQuestion(Connection connection, UC9PersianTypingQuestionDTO question, int order)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_QUESTION, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, question.getChapterId());
            statement.setString(2, question.getPrompt());
            statement.setInt(3, order);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("A Persian typing question could not be inserted.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("A Persian typing question ID was not generated.");
    }

    private boolean lockQuestion(Connection connection, int chapterId, int questionId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(LOCK_QUESTION)) {
            statement.setInt(1, chapterId);
            statement.setInt(2, questionId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next();
            }
        }
    }

    private void saveModel(Connection connection, int questionId, String modelAnswer) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SAVE_MODEL)) {
            statement.setInt(1, questionId);
            statement.setString(2, modelAnswer);
            statement.setString(3, modelAnswer);
            statement.executeUpdate();
        }
    }

    private Set<Integer> lockAlternativeIds(Connection connection, int questionId) throws SQLException {
        Set<Integer> ids = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(LOCK_ALTERNATIVES)) {
            statement.setInt(1, questionId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    if (rows.getInt("display_order") <= 0) {
                        throw new SQLException("Saved alternative positions must be positive.");
                    }
                    ids.add(rows.getInt("alternative_id"));
                }
            }
        }
        return ids;
    }

    private void saveAlternatives(Connection connection, int questionId,
            List<UC9AcceptedAlternativeDTO> alternatives, Set<Integer> savedIds) throws SQLException {
        Set<Integer> removedIds = new HashSet<>(savedIds);
        for (UC9AcceptedAlternativeDTO alternative : alternatives) {
            if (alternative == null || (alternative.getQuestionId() != 0
                    && alternative.getQuestionId() != questionId)) {
                throw new SQLException("An alternative does not belong to this question.");
            }
            if (alternative.getAlternativeId() != 0 && !removedIds.remove(alternative.getAlternativeId())) {
                throw new SQLException("An alternative changed or was listed twice. Reload the question.");
            }
        }
        deleteAlternatives(connection, questionId, removedIds);
        if (alternatives.isEmpty()) {
            return;
        }
        if (removedIds.size() < savedIds.size()) {
            // Move retained alternatives out of the positive order range before assigning their new positions.
            try (PreparedStatement statement = connection.prepareStatement(PARK_ALTERNATIVE_ORDER)) {
                statement.setInt(1, questionId);
                statement.executeUpdate();
            }
        }
        try (PreparedStatement insert = connection.prepareStatement(INSERT_ALTERNATIVE);
                PreparedStatement update = connection.prepareStatement(UPDATE_ALTERNATIVE)) {
            int position = 1;
            for (UC9AcceptedAlternativeDTO alternative : alternatives) {
                int alternativeId = alternative.getAlternativeId();
                PreparedStatement statement = alternativeId == 0 ? insert : update;
                statement.setString(1, alternative.getAnswerText());
                statement.setInt(2, position++);
                statement.setInt(3, questionId);
                if (alternativeId != 0) {
                    statement.setInt(4, alternativeId);
                }
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("A Persian typing alternative could not be saved.");
                }
            }
        }
    }

    private void deleteAlternatives(Connection connection, int questionId, Set<Integer> removedIds)
            throws SQLException {
        if (removedIds.isEmpty()) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(DELETE_ALTERNATIVE)) {
            statement.setInt(1, questionId);
            for (int alternativeId : removedIds) {
                statement.setInt(2, alternativeId);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("A Persian typing alternative could not be removed.");
                }
            }
        }
    }

    private void requireQuestion(UC9PersianTypingQuestionDTO question) {
        if (question == null) {
            throw new DataAccessException("Persian typing question is missing.", null);
        }
    }

    private void requireAutoCommit(Connection connection) throws SQLException {
        if (!connection.getAutoCommit()) {
            throw new SQLException("Another transaction is already active.");
        }
    }

    private <T> T inChapterTransaction(int chapterId, String message, TransactionWork<T> work) {
        try {
            Connection connection = connections.open();
            synchronized (connection) {
                requireAutoCommit(connection);
                connection.setAutoCommit(false);
                boolean transactionFinished = false;
                Throwable failure = null;
                try {
                    MySQLQuestionOrderDAO.lockChapter(connection, chapterId);
                    T result = work.execute(connection);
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
        } catch (SQLException | RuntimeException e) {
            throw new DataAccessException(message, e);
        }
    }

    private void closeAfterFailure(Connection connection, Throwable error) {
        try {
            connection.close();
        } catch (SQLException closeError) {
            error.addSuppressed(closeError);
        }
    }

    @FunctionalInterface
    interface ConnectionSource {
        Connection open() throws SQLException;
    }

    @FunctionalInterface
    private interface TransactionWork<T> {
        T execute(Connection connection) throws SQLException;
    }
}
