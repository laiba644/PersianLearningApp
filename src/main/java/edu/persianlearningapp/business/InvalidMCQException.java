package edu.persianlearningapp.business;

public class InvalidMCQException extends BusinessException {
    private static final long serialVersionUID = 1L;

    public InvalidMCQException(String message) {
        super(message);
    }
}