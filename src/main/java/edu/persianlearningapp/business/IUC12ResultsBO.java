package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ExerciseResultDTO;
import edu.persianlearningapp.DTO.UC12ResultsDTO;

public interface IUC12ResultsBO {
    UC12ResultsDTO prepareResults(ExerciseResultDTO result);
}
