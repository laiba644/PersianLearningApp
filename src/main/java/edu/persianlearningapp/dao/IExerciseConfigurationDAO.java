package edu.persianlearningapp.dao;

import edu.persianlearningapp.DTO.ExerciseConfiguration;

public interface IExerciseConfigurationDAO {

    ExerciseConfiguration findExerciseConfiguration(int chapterId);

    void saveExerciseConfiguration(ExerciseConfiguration configuration);
}