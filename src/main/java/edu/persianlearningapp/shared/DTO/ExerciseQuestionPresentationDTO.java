
package edu.persianlearningapp.shared.DTO;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class ExerciseQuestionPresentationDTO
        implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int questionId;
    private final int chapterId;
    private final ExerciseTypeEnum exerciseType;
    private final String prompt;
    private final int displayOrder;

    private final List<ExerciseChoiceDTO> options;
    private final List<ExerciseChoiceDTO> leftChoices;
    private final List<ExerciseChoiceDTO> rightChoices;

    private ExerciseQuestionPresentationDTO(
            int questionId,
            int chapterId,
            ExerciseTypeEnum exerciseType,
            String prompt,
            int displayOrder,
            List<ExerciseChoiceDTO> options,
            List<ExerciseChoiceDTO> leftChoices,
            List<ExerciseChoiceDTO> rightChoices) {

        this.questionId = questionId;
        this.chapterId = chapterId;

        this.exerciseType = Objects.requireNonNull(
                exerciseType, "exerciseType");

        this.prompt = Objects.requireNonNull(
                prompt, "prompt");

        this.displayOrder = displayOrder;
        this.options = copyChoices(options);
        this.leftChoices = copyChoices(leftChoices);
        this.rightChoices = copyChoices(rightChoices);
    }

    public static ExerciseQuestionPresentationDTO
            forMultipleChoice(
                    int questionId,
                    int chapterId,
                    String prompt,
                    int displayOrder,
                    List<ExerciseChoiceDTO> options) {

        return new ExerciseQuestionPresentationDTO(
                questionId,
                chapterId,
                ExerciseTypeEnum.MULTIPLE_CHOICE,
                prompt,
                displayOrder,
                options,
                Collections.emptyList(),
                Collections.emptyList());
    }

    public static ExerciseQuestionPresentationDTO
            forMatching(
                    int questionId,
                    int chapterId,
                    String prompt,
                    int displayOrder,
                    List<ExerciseChoiceDTO> leftChoices,
                    List<ExerciseChoiceDTO> rightChoices) {

        return new ExerciseQuestionPresentationDTO(
                questionId,
                chapterId,
                ExerciseTypeEnum.VOCABULARY_MATCHING,
                prompt,
                displayOrder,
                Collections.emptyList(),
                leftChoices,
                rightChoices);
    }

    public static ExerciseQuestionPresentationDTO
            forTypedAnswer(
                    int questionId,
                    int chapterId,
                    ExerciseTypeEnum exerciseType,
                    String prompt,
                    int displayOrder) {

        if (exerciseType != ExerciseTypeEnum.SENTENCE_COMPLETION
                && exerciseType != ExerciseTypeEnum.TRANSLATION
                && exerciseType != ExerciseTypeEnum.PERSIAN_TYPING) {

            throw new IllegalArgumentException(
                    "Expected a typed question type");
        }

        return new ExerciseQuestionPresentationDTO(
                questionId,
                chapterId,
                exerciseType,
                prompt,
                displayOrder,
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList());
    }

    private static List<ExerciseChoiceDTO> copyChoices(
            List<ExerciseChoiceDTO> choices) {

        return Collections.unmodifiableList(
                new ArrayList<>(choices));
    }

    public int getQuestionId() {
        return questionId;
    }

    public int getChapterId() {
        return chapterId;
    }

    public ExerciseTypeEnum getExerciseType() {
        return exerciseType;
    }

    public String getPrompt() {
        return prompt;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public List<ExerciseChoiceDTO> getOptions() {
        return options;
    }

    public List<ExerciseChoiceDTO> getLeftChoices() {
        return leftChoices;
    }

    public List<ExerciseChoiceDTO> getRightChoices() {
        return rightChoices;
    }
}
