
package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.Objects;

public final class ExerciseChoiceDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int choiceId;
    private final String text;

    public ExerciseChoiceDTO(int choiceId, String text) {
        this.choiceId = choiceId;
        this.text = Objects.requireNonNull(text, "text");
    }

    public int getChoiceId() {
        return choiceId;
    }

    public String getText() {
        return text;
    }
}
