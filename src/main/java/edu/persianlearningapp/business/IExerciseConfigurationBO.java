package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ExerciseConfigurationDTO;

public interface IExerciseConfigurationBO {
    ExerciseConfigurationDTO getConfiguration(int chapterId);
    void saveConfiguration(ExerciseConfigurationDTO configuration);
}
