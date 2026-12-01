package edu.persianlearningapp.business;

import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;

public interface IExerciseConfigurationBO {
    ExerciseConfigurationDTO getConfiguration(int chapterId);
    void saveConfiguration(ExerciseConfigurationDTO configuration);
}
