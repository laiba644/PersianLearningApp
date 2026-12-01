package edu.persianlearningapp.shared.DTO;
import java.io.Serializable;
public class UC2ChapterComponentDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private int id;
    private int chapterId;
    private String componentType; 
    private int displayOrder;

    public UC2ChapterComponentDTO(int id, int chapterId, String componentType, int displayOrder) {
        this.id = id;
        this.chapterId = chapterId;
        this.componentType = componentType;
        this.displayOrder = displayOrder;
    }
    public int getId() {
    	return id; 
    	}
    public void setId(int id) { 
    	this.id = id; 
    	}
    public int getChapterId() {
    	return chapterId; 
    	}
    public void setChapterId(int chapterId) {
    	this.chapterId = chapterId; 
    	}
    public String getComponentType() { 
    	return componentType;
    	}
    public void setComponentType(String componentType) {
    	this.componentType = componentType; 
    	}
    public int getDisplayOrder() { 
    	return displayOrder; 
    	}
    public void setDisplayOrder(int displayOrder) { 
    	this.displayOrder = displayOrder;
    	}
}
