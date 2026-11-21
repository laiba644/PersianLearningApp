package edu.persianlearningapp.DTO;

import java.util.ArrayList;
import java.util.List;

public class UC8TranslationQuestionDTO extends ExerciseQuestionDTO {

    private String modelTranslation;
    private List<AcceptedAlternative> alternatives;

    public UC8TranslationQuestionDTO(int questionId, int chapterId,
            String sourceText, String modelTranslation,
            int displayOrder) {

        super(questionId, chapterId,
                ExerciseTypeEnum.TRANSLATION,
                sourceText, displayOrder);

        this.modelTranslation = modelTranslation;
        this.alternatives = new ArrayList<AcceptedAlternative>();
    }

    public String getSourceText() {
        return getPrompt();
    }

    public void setSourceText(String sourceText) {
        setPrompt(sourceText);
    }

    public String getModelTranslation() {
        return modelTranslation;
    }

    public void setModelTranslation(String modelTranslation) {
        this.modelTranslation = modelTranslation;
    }

    public List<AcceptedAlternative> getAlternatives() {
        return alternatives;
    }

    public void setAlternatives(List<AcceptedAlternative> alternatives) {
        if (alternatives == null) {
            this.alternatives = new ArrayList<AcceptedAlternative>();
        } else {
            this.alternatives =
                    new ArrayList<AcceptedAlternative>(alternatives);
        }
    }

    public void addAlternative(AcceptedAlternative alternative) {
        if (alternative != null) {
            alternatives.add(alternative);
        }
    }

    public void removeAlternative(AcceptedAlternative alternative) {
        alternatives.remove(alternative);
    }
}
