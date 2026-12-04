package edu.persianlearningapp.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import edu.persianlearningapp.dao.DataAccessException;

public final class MySQLChapterRevisionDAO {
    private static final String FIND_REVISION =
            "SELECT chapter_revision FROM chapters WHERE chapter_id = ?";

    private static final String RENAME_IF_CURRENT =
            "UPDATE chapters SET title = ?, chapter_revision = chapter_revision + 1 "
            + "WHERE chapter_id = ? AND chapter_revision = ?";

    private static final String DELETE_IF_CURRENT =
            "DELETE FROM chapters WHERE chapter_id = ? AND chapter_revision = ?";

    private static final String ADVANCE_IF_CURRENT =
            "UPDATE chapters SET chapter_revision = chapter_revision + 1 "
            + "WHERE chapter_id = ? AND chapter_revision = ?";

    public String findRevision(int chapterId) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement query = connection.prepareStatement(FIND_REVISION)) {
                query.setInt(1, chapterId);
                try (ResultSet result = query.executeQuery()) {
                    return result.next() ? Long.toString(result.getLong(1)) : null;
                }
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not load the chapter revision.", failure);
        }
    }

    public boolean renameIfCurrent(int chapterId, String title, long expectedRevision) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement update = connection.prepareStatement(RENAME_IF_CURRENT)) {
                update.setString(1, title);
                update.setInt(2, chapterId);
                update.setLong(3, expectedRevision);
                return update.executeUpdate() == 1;
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not rename the chapter.", failure);
        }
    }

    public boolean deleteIfCurrent(int chapterId, long expectedRevision) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement delete = connection.prepareStatement(DELETE_IF_CURRENT)) {
                delete.setInt(1, chapterId);
                delete.setLong(2, expectedRevision);
                return delete.executeUpdate() == 1;
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not delete the chapter.", failure);
        }
    }

    public boolean writeIfCurrent(int chapterId, long expectedRevision, Runnable write) {
        try {
            Connection connection = DatabaseConnection.open();
            if (!connection.getAutoCommit()) {
                throw new SQLException("The database connection already has a transaction.");
            }
            connection.setAutoCommit(false);

            Throwable transactionFailure = null;
            boolean resetAutoCommit = true;
            try {
                if (!advanceRevision(connection, chapterId, expectedRevision)) {
                    connection.rollback();
                    return false;
                }
                write.run();
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException | Error failure) {
                transactionFailure = failure;
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    resetAutoCommit = false;
                    failure.addSuppressed(rollbackFailure);
                    closeAfterFailure(connection, failure);
                }
                throw failure;
            } finally {
                if (resetAutoCommit) {
                    try {
                        connection.setAutoCommit(true);
                    } catch (SQLException resetFailure) {
                        closeAfterFailure(connection, resetFailure);
                        if (transactionFailure != null) {
                            transactionFailure.addSuppressed(resetFailure);
                        } else {
                            throw resetFailure;
                        }
                    }
                }
            }
        } catch (SQLException failure) {
            throw new DataAccessException("Could not save chapter changes.", failure);
        }
    }

    private boolean advanceRevision(Connection connection, int chapterId, long expectedRevision)
            throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(ADVANCE_IF_CURRENT)) {
            update.setInt(1, chapterId);
            update.setLong(2, expectedRevision);
            return update.executeUpdate() == 1;
        }
    }

    private void closeAfterFailure(Connection connection, Throwable failure) {
        try {
            connection.close();
        } catch (SQLException closeFailure) {
            failure.addSuppressed(closeFailure);
        }
    }
}
