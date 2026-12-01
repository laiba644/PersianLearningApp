package edu.persianlearningapp.business;

import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;

public interface IUC12ResultsBO {
    UC12ResultsDTO prepareResults(ExerciseResultDTO result);
}
