
package edu.persianlearningapp.shared.DTO;

import java.util.ArrayList;
import java.util.List;

public class UC7SentenceCompletionQuestionDTO extends ExerciseQuestionDTO {

    private static final long serialVersionUID = 1L;
    private String modelCompletion;
    private List<UC7UC8AcceptedAlternative> alternatives;

    public UC7SentenceCompletionQuestionDTO(int questionId, int chapterId,
            String incompleteSentence, String modelCompletion,
            int displayOrder) {

        super(questionId, chapterId,
                ExerciseTypeEnum.SENTENCE_COMPLETION,
                incompleteSentence, displayOrder);

        this.modelCompletion = modelCompletion;
        this.alternatives = new ArrayList<UC7UC8AcceptedAlternative>();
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
