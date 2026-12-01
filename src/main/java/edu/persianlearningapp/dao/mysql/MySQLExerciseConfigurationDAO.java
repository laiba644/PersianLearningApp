package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IExerciseConfigurationDAO;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class MySQLExerciseConfigurationDAO implements IExerciseConfigurationDAO {
    private static final String FIND_CONFIGURATION ="SELECT exercise_type FROM chapter_exercise_types " + "WHERE chapter_id = ? AND is_enabled = 1";
    private static final String SAVE_CONFIGURATION =
            "INSERT INTO chapter_exercise_types (chapter_id, exercise_type, is_enabled) "
            + "VALUES (?, ?, ?), (?, ?, ?), (?, ?, ?), (?, ?, ?), (?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE is_enabled = VALUES(is_enabled)";
    @Override
    public ExerciseConfigurationDTO findExerciseConfiguration(int chapterId) {
        ExerciseConfigurationDTO configuration =
                new ExerciseConfigurationDTO(chapterId);
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement statement =connection.prepareStatement(FIND_CONFIGURATION)) {
                statement.setInt(1, chapterId);
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        ExerciseTypeEnum type = ExerciseTypeEnum.valueOf(
                                results.getString("exercise_type"));
                        configuration.addExerciseType(type);
                    }
                }
            }
            return configuration;

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not load exercise configuration.", e);
        }
    }
    @Override
    public void saveExerciseConfiguration(ExerciseConfigurationDTO configuration) {
        try {
            Connection connection = DatabaseConnection.open();
            try (PreparedStatement statement =connection.prepareStatement(SAVE_CONFIGURATION)) {
                int parameter = 1;
                for (ExerciseTypeEnum type : ExerciseTypeEnum.values()) {
                    statement.setInt(parameter++, configuration.getChapterId());
                    statement.setString(parameter++, type.name());
                    statement.setBoolean(parameter++, configuration.hasExerciseType(type));
                }
                statement.executeUpdate();
            }

        } catch (SQLException e) {
            throw new DataAccessException(
                    "Could not save exercise configuration.", e);
        }
    }
}
