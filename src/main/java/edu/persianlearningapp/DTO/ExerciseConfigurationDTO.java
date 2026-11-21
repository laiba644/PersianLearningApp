package edu.persianlearningapp.DTO;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public class ExerciseConfigurationDTO {
    private final int chapterId;
    private final Set<ExerciseTypeEnum> selectedTypes =
            EnumSet.noneOf(ExerciseTypeEnum.class);
    public ExerciseConfigurationDTO(int chapterId) {
        this.chapterId = chapterId;
    }
    public int getChapterId() {
        return chapterId;
    }
    public Set<ExerciseTypeEnum> getSelectedTypes() {
        return Collections.unmodifiableSet(selectedTypes);
    }
    public void addExerciseType(ExerciseTypeEnum type) {
        selectedTypes.add(type);
    }
    public void removeExerciseType(ExerciseTypeEnum type) {
        selectedTypes.remove(type);
    }
    public boolean hasExerciseType(ExerciseTypeEnum type) {
        return selectedTypes.contains(type);
    }
}