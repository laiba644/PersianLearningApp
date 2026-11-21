
package edu.persianlearningapp.DTO;

import java.util.ArrayList;
import java.util.List;

public class UC7SentenceCompletionQuestionDTO extends ExerciseQuestionDTO {

    private String modelCompletion;
    private List<AcceptedAlternative> alternatives;

    public UC7SentenceCompletionQuestionDTO(int questionId, int chapterId,
            String incompleteSentence, String modelCompletion,
            int displayOrder) {

        super(questionId, chapterId,
                ExerciseTypeEnum.SENTENCE_COMPLETION,
                incompleteSentence, displayOrder);

        this.modelCompletion = modelCompletion;
        this.alternatives = new ArrayList<AcceptedAlternative>();
    }

    public String getIncompleteSentence() {
        return getPrompt();
    }

    public void setIncompleteSentence(String incompleteSentence) {
        setPrompt(incompleteSentence);
    }

    public String getModelCompletion() {
        return modelCompletion;
    }

    public void setModelCompletion(String modelCompletion) {
        this.modelCompletion = modelCompletion;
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
