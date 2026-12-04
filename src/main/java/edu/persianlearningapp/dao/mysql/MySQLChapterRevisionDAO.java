package edu.persianlearningapp.dao.mysql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import edu.persianlearningapp.dao.DataAccessException;

public final class MySQLChapterRevisionDAO {
    private static final String FIND_REVISION =
            "SELECT chapter_revision FROM chapters WHERE chapter_id = ?";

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
}