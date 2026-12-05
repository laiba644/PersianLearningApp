package edu.persianlearningapp.client;

import java.util.Objects;

public class RemoteAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public enum Category {
        VALIDATION,
        BUSINESS,
        CONFLICT,
        SERVER,
        TRANSPORT,
        UNKNOWN_OUTCOME
    }

    private final Category category;

    public RemoteAccessException(Category category, String message) {
        super(Objects.requireNonNull(message, "message"));
        this.category = Objects.requireNonNull(category, "category");
    }

    public RemoteAccessException(Category category, String message, Throwable cause) {
        super(Objects.requireNonNull(message, "message"), cause);
        this.category = Objects.requireNonNull(category, "category");
    }

    public Category getCategory() {
        return category;
    }
}
