package edu.persianlearningapp.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class UC5MultipleChoiceQuestion extends ExerciseQuestion {
    private final List<UC5AnswerOption> options = new ArrayList<UC5AnswerOption>();
    private UC5MultipleChoiceQuestion(Builder builder) {
        super(builder.questionId, builder.chapterId, ExerciseTypeEnum.MULTIPLE_CHOICE, builder.prompt, builder.displayOrder);
    }
    public List<UC5AnswerOption> getOptions() {
        return Collections.unmodifiableList(options);
    }
    public void addOption(UC5AnswerOption option) {
        options.add(option);
    }
    public void removeOption(UC5AnswerOption option) {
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
        public UC5MultipleChoiceQuestion build() {
            return new UC5MultipleChoiceQuestion(this);
        }
    }
}