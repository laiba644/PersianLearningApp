package edu.persianlearningapp.DTO;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ChapterDTO {
    private int id;
    private String title;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private final List<ChapterComponentDTO> components = new ArrayList<ChapterComponentDTO>();
    private final List<GlossaryEntryDTO> glossaryEntries = new ArrayList<GlossaryEntryDTO>();

    public ChapterDTO(int id, String title) {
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
    public List<ChapterComponentDTO> getComponents() {
    	return Collections.unmodifiableList(components); 
    	}
    public void addComponent(ChapterComponentDTO component) { 
    	components.add(component); 
    	}
    public List<GlossaryEntryDTO> getGlossaryEntries() { 
    	return Collections.unmodifiableList(glossaryEntries); 
    	}
    public void addGlossaryEntry(GlossaryEntryDTO entry) { 
    	glossaryEntries.add(entry);
    	}
}
