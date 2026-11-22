
package edu.persianlearningapp.DTO;

public class UC7UC8AcceptedAlternative {

    private int alternativeId;
    private final int questionId;
    private String answerText;
    private int displayOrder;

    public UC7UC8AcceptedAlternative(int alternativeId, int questionId,
            String answerText, int displayOrder) {
        this.alternativeId = alternativeId;
        this.questionId = questionId;
        this.answerText = answerText;
        this.displayOrder = displayOrder;
    }

    public int getAlternativeId() {
        return alternativeId;
    }

    public void setAlternativeId(int alternativeId) {
        this.alternativeId = alternativeId;
    }

    public int getQuestionId() {
        return questionId;
    }

    public String getAnswerText() {
        return answerText;
    }

    public void setAnswerText(String answerText) {
        this.answerText = answerText;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}
