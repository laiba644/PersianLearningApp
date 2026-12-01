package edu.persianlearningapp.DTO;

import java.io.Serializable;

public class UC6MatchingPairDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private int pairId;
    private String leftText;
    private String rightText;
    private int displayOrder;

    public UC6MatchingPairDTO(int pairId, String leftText,
            String rightText, int displayOrder) {
        this.pairId = pairId;
        this.leftText = leftText;
        this.rightText = rightText;
        this.displayOrder = displayOrder;
    }

    public int getPairId() {
        return pairId;
    }

    public void setPairId(int pairId) {
        this.pairId = pairId;
    }

    public String getLeftText() {
        return leftText;
    }

    public void setLeftText(String leftText) {
        this.leftText = leftText;
    }

    public String getRightText() {
        return rightText;
    }

    public void setRightText(String rightText) {
        this.rightText = rightText;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}