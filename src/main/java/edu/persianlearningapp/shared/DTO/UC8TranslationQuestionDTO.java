package edu.persianlearningapp.shared.DTO;

import java.util.ArrayList;
import java.util.List;

public class UC8TranslationQuestionDTO extends ExerciseQuestionDTO {

    private static final long serialVersionUID = 1L;
    private String modelTranslation;
    private List<UC7UC8AcceptedAlternative> alternatives;

    public UC8TranslationQuestionDTO(int questionId, int chapterId,
            String sourceText, String modelTranslation,
            int displayOrder) {

        super(questionId, chapterId,
                ExerciseTypeEnum.TRANSLATION,
                sourceText, displayOrder);

        this.modelTranslation = modelTranslation;
        this.alternatives = new ArrayList<UC7UC8AcceptedAlternative>();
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

    public List<UC7UC8AcceptedAlternative> getAlternatives() {
        return alternatives;
    }

    public void setAlternatives(List<UC7UC8AcceptedAlternative> alternatives) {
        if (alternatives == null) {
            this.alternatives = new ArrayList<UC7UC8AcceptedAlternative>();
        } else {
            this.alternatives =
                    new ArrayList<UC7UC8AcceptedAlternative>(alternatives);
        }
    }

    public void addAlternative(UC7UC8AcceptedAlternative alternative) {
        if (alternative != null) {
            alternatives.add(alternative);
        }
    }

    public void removeAlternative(UC7UC8AcceptedAlternative alternative) {
        alternatives.remove(alternative);
    }
}
