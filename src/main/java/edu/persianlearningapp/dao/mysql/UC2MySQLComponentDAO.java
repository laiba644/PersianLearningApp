
package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.IUC2ComponentDAO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.dao.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class UC2MySQLComponentDAO implements IUC2ComponentDAO {

    @Override
    public List<UC2ChapterComponentDTO> findComponentsByChapterId(int chapterId) {
        String sql =
                "SELECT component_id, chapter_id, component_type, display_order "
              + "FROM chapter_components "
              + "WHERE chapter_id = ? "
              + "ORDER BY display_order ASC";

        List<UC2ChapterComponentDTO> components =
                new ArrayList<UC2ChapterComponentDTO>();

        try {
            Connection connection = DatabaseConnection.open();

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setInt(1, chapterId);

                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        components.add(new UC2ChapterComponentDTO(
                                result.getInt("component_id"),
                                result.getInt("chapter_id"),
                                result.getString("component_type"),
                                result.getInt("display_order")
                        ));
                    }
                }

                return components;
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Unable to load chapter structure.", e);
        }
    }

    @Override
    public void replaceStructure(
            int chapterId,
            List<UC2ChapterComponentDTO> components) {

        if (chapterId <= 0) {
            throw new IllegalArgumentException(
                    "Chapter id must be positive.");
        }

        if (components == null) {
            throw new IllegalArgumentException(
                    "Components list is required.");
        }

        String selectSql =
                "SELECT component_id, chapter_id, component_type, display_order "
              + "FROM chapter_components WHERE chapter_id = ?";

        String shiftSql =
                "UPDATE chapter_components "
              + "SET display_order = -component_id WHERE chapter_id = ?";

        String deleteSql =
                "DELETE FROM chapter_components "
              + "WHERE chapter_id = ? AND component_type = ?";

        String insertSql =
                "INSERT INTO chapter_components "
              + "(chapter_id, component_type, display_order) "
              + "VALUES (?, ?, ?)";

        String updateOrderSql =
                "UPDATE chapter_components "
              + "SET display_order = ? "
              + "WHERE chapter_id = ? AND component_type = ?";

        try {
            Connection connection = DatabaseConnection.open();

            boolean originalAutoCommit = connection.getAutoCommit();
            Throwable transactionFailure = null;

            try {
                // Start a transaction only if this method owns it.
                if (originalAutoCommit) {
                    connection.setAutoCommit(false);
                }

                Map<String, UC2ChapterComponentDTO> existing =
                        new HashMap<String, UC2ChapterComponentDTO>();

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setInt(1, chapterId);

                    try (ResultSet result = statement.executeQuery()) {
                        while (result.next()) {
                            UC2ChapterComponentDTO component =
                                    new UC2ChapterComponentDTO(
                                            result.getInt("component_id"),
                                            result.getInt("chapter_id"),
                                            result.getString("component_type"),
                                            result.getInt("display_order")
                                    );

                            existing.put(
                                    component.getComponentType(), component);
                        }
                    }
                }

                Set<String> requestedTypes = new HashSet<String>();

                for (UC2ChapterComponentDTO component : components) {
                    if (component == null
                            || component.getComponentType() == null
                            || component.getDisplayOrder() <= 0) {

                        throw new IllegalArgumentException(
                                "Invalid chapter component.");
                    }

                    if (!requestedTypes.add(component.getComponentType())) {
                        throw new IllegalArgumentException(
                                "Duplicate component type: "
                                + component.getComponentType());
                    }
                }

                // Move existing orders out of the way before assigning new ones.
                try (PreparedStatement statement =
                             connection.prepareStatement(shiftSql)) {

                    statement.setInt(1, chapterId);
                    statement.executeUpdate();
                }

                // Delete only removed types. Their dependent content is
                // deleted by the database's ON DELETE CASCADE constraint.
                try (PreparedStatement statement =
                             connection.prepareStatement(deleteSql)) {

                    for (String existingType : existing.keySet()) {
                        if (!requestedTypes.contains(existingType)) {
                            statement.setInt(1, chapterId);
                            statement.setString(2, existingType);
                            statement.addBatch();
                        }
                    }

                    statement.executeBatch();
                }

                // Insert only new types. Existing component IDs are preserved.
                try (PreparedStatement statement =
                             connection.prepareStatement(insertSql)) {

                    int temporaryOrder = Integer.MIN_VALUE;

                    for (UC2ChapterComponentDTO component : components) {
                        if (!existing.containsKey(
                                component.getComponentType())) {

                            statement.setInt(1, chapterId);
                            statement.setString(
                                    2, component.getComponentType());
                            statement.setInt(3, temporaryOrder++);
                            statement.addBatch();
                        }
                    }

                    statement.executeBatch();
                }

                // Apply the final display order.
                try (PreparedStatement statement =
                             connection.prepareStatement(updateOrderSql)) {

                    for (UC2ChapterComponentDTO component : components) {
                        statement.setInt(
                                1, component.getDisplayOrder());
                        statement.setInt(2, chapterId);
                        statement.setString(
                                3, component.getComponentType());
                        statement.addBatch();
                    }

                    statement.executeBatch();
                }

                // Commit only if this method started the transaction.
                if (originalAutoCommit) {
                    connection.commit();
                }

            } catch (SQLException | RuntimeException e) {

                transactionFailure = e;

                // Roll back only the transaction owned by this method.
                if (originalAutoCommit) {
                    try {
                        connection.rollback();
                    } catch (SQLException rollbackError) {
                        e.addSuppressed(rollbackError);
                    }
                }

                throw e;

            } finally {

                // Restore the original auto-commit setting.
                // If another method owns the transaction, do not change it.
                if (originalAutoCommit) {
                    try {
                        connection.setAutoCommit(true);
                    } catch (SQLException restoreError) {
                        if (transactionFailure != null) {
                            transactionFailure.addSuppressed(restoreError);
                        } else {
                            throw restoreError;
                        }
                    }
                }
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Unable to save chapter structure.", e);
        }
    }
}
