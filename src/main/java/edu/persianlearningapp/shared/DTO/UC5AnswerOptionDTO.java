package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;

public class UC5AnswerOptionDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private short optionId;
    private String optionText;
    private short displayOrder;
    private boolean correct;
    public UC5AnswerOptionDTO(short optionId, String optionText, short displayOrder, boolean correct) {
        this.optionId = optionId;
        this.optionText = optionText;
        this.displayOrder = displayOrder;
        this.correct = correct;
    }
    public short getOptionId() {
        return optionId;
    }
    public void setOptionId(short optionId) {
        this.optionId = optionId;
    }
    public String getOptionText() {
        return optionText;
    }
    public void setOptionText(String optionText) {
        this.optionText = optionText;
    }
    public short getDisplayOrder() {
        return displayOrder;
    }
    public void setDisplayOrder(short displayOrder) {
        this.displayOrder = displayOrder;
    }
    public boolean isCorrect() {
        return correct;
    }
    public void setCorrect(boolean correct) {
        this.correct = correct;
    }
}