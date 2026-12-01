package edu.persianlearningapp.shared.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class UC9PersianTypingQuestionDTO extends ExerciseQuestionDTO {

    private static final long serialVersionUID = 1L;
    private String modelAnswer;
    private List<UC9AcceptedAlternativeDTO> alternatives = Collections.emptyList();

    public UC9PersianTypingQuestionDTO(int questionId, int chapterId,
            String prompt, String modelAnswer, int displayOrder) {
        super(questionId, chapterId, ExerciseTypeEnum.PERSIAN_TYPING, prompt, displayOrder);
        this.modelAnswer = modelAnswer;
    }

    public String getModelAnswer() {
        return modelAnswer;
    }

    public void setModelAnswer(String modelAnswer) {
        this.modelAnswer = modelAnswer;
    }

    public List<UC9AcceptedAlternativeDTO> getAlternatives() {
        return alternatives;
    }

    public void setAlternatives(List<UC9AcceptedAlternativeDTO> alternatives) {
        this.alternatives = alternatives == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(alternatives));
    }
}
