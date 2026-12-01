package edu.persianlearningapp.dao;

import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;

public interface IExerciseConfigurationDAO {

    ExerciseConfigurationDTO findExerciseConfiguration(int chapterId);

    void saveExerciseConfiguration(ExerciseConfigurationDTO configuration);
}