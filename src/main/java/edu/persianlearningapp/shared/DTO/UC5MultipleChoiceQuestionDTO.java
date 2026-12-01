package edu.persianlearningapp.shared.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UC5MultipleChoiceQuestionDTO extends ExerciseQuestionDTO {

    private static final long serialVersionUID = 1L;
    private final List<UC5AnswerOptionDTO> options = new ArrayList<UC5AnswerOptionDTO>();
    private UC5MultipleChoiceQuestionDTO(Builder builder) {
        super(builder.questionId, builder.chapterId, ExerciseTypeEnum.MULTIPLE_CHOICE, builder.prompt, builder.displayOrder);
    }
    public List<UC5AnswerOptionDTO> getOptions() {
        return Collections.unmodifiableList(options);
    }
    public void addOption(UC5AnswerOptionDTO option) {
        options.add(option);
    }
    public void removeOption(UC5AnswerOptionDTO option) {
        options.remove(option);
    }
    public static class Builder {
        private int questionId;
        private int chapterId;
        private String prompt;
        private int displayOrder;

        public Builder questionId(int questionId) {
            this.questionId = questionId;
            return this;
        }
        public Builder chapterId(int chapterId) {
            this.chapterId = chapterId;
            return this;
        }
       public Builder prompt(String prompt) {
            this.prompt = prompt;
            return this;
        }

        public Builder displayOrder(int displayOrder) {
            this.displayOrder = displayOrder;
            return this;
        }
        public UC5MultipleChoiceQuestionDTO build() {
            return new UC5MultipleChoiceQuestionDTO(this);
        }
    }
}