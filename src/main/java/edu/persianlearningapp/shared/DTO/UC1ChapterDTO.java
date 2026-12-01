package edu.persianlearningapp.shared.DTO;
import java.io.Serializable;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UC1ChapterDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private int id;
    private String title;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private final List<UC2ChapterComponentDTO> components = new ArrayList<UC2ChapterComponentDTO>();
    private final List<UC4GlossaryEntryDTO> glossaryEntries = new ArrayList<UC4GlossaryEntryDTO>();

    public UC1ChapterDTO(int id, String title) {
        this.id = id;
        this.title = title;
    }
    public int getId() {
    	return id;
    	}
    public void setId(int id) { 
    	this.id = id; 
    	}
    public String getTitle() {
    	return title; 
    	}
    public void setTitle(String title) { 
    	this.title = title;
    	}
    public Timestamp getCreatedAt() { 
    	return createdAt; 
    	}
    public void setCreatedAt(Timestamp createdAt) { 
    	this.createdAt = createdAt;
    	}
    public Timestamp getUpdatedAt() { 
    	return updatedAt; 
    	}
    public void setUpdatedAt(Timestamp updatedAt) {
    	this.updatedAt = updatedAt;
    	}
    public List<UC2ChapterComponentDTO> getComponents() {
    	return Collections.unmodifiableList(components); 
    	}
    public void addComponent(UC2ChapterComponentDTO component) { 
    	components.add(component); 
    	}
    public List<UC4GlossaryEntryDTO> getGlossaryEntries() { 
    	return Collections.unmodifiableList(glossaryEntries); 
    	}
    public void addGlossaryEntry(UC4GlossaryEntryDTO entry) { 
    	glossaryEntries.add(entry);
    	}
}
