package edu.persianlearningapp.observer;

import edu.persianlearningapp.DTO.LearningEventDTO;

public class LearningEventSource extends Observable {
    private LearningEventDTO latestEvent;
    public LearningEventDTO getLatestEvent() { 
    	return latestEvent; 
    	}
    public void publish(LearningEventDTO event) {
        if (event == null) 
        	throw new IllegalArgumentException("event cannot be null");
        latestEvent = event;
        notifyObservers();
    }
    protected void dispatch(Observer observer) { 
    	observer.update(this); 
    	}
    
}
