package edu.persianlearningapp.DTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public class UC5MultipleChoiceQuestion extends ExerciseQuestion {
    private final List<UC5AnswerOption> options = new ArrayList<UC5AnswerOption>();
    public UC5MultipleChoiceQuestion(int questionId, int chapterId, String prompt, int displayOrder) {
        super(questionId, chapterId, ExerciseTypeEnum.MULTIPLE_CHOICE, prompt, displayOrder);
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
}