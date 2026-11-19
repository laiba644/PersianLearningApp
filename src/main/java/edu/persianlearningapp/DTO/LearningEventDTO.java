package edu.persianlearningapp.DTO;

public class LearningEventDTO {
    private final String type;
    private final int chapterId;
    public LearningEventDTO(String type, int chapterId) {
        this.type = type;
        this.chapterId = chapterId;
    }
    public String getType() {
    	return type; 
    	}
    public int getChapterId() { 
    	return chapterId;
    	}
}
