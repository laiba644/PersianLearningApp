package edu.persianlearningapp.presentation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;

public class UC11ExerciseSession {

    private final ExercisePresentationDTO presentation;
    private final Map<Integer, ExerciseQuestionSubmissionDTO> responses = new LinkedHashMap<>();

    private int currentQuestionIndex;
    private boolean confirmingSubmission;
    private boolean submitted;

    public UC11ExerciseSession(ExercisePresentationDTO presentation) {
        this.presentation = Objects.requireNonNull(presentation, "presentation");
        if (presentation.getQuestions() == null || presentation.getQuestions().isEmpty()) {
            throw new IllegalArgumentException("مشق میں کوئی سوال موجود نہیں ہے۔");
        }
    }

    public String getExerciseId() {
        return presentation.getExerciseId();
    }

    public int getChapterId() {
        return presentation.getChapterId();
    }

    public String getChapterTitle() {
        return presentation.getChapterTitle();
    }

    public List<ExerciseQuestionPresentationDTO> getQuestions() {
        return presentation.getQuestions();
    }

    public int getQuestionCount() {
        return presentation.getQuestions().size();
    }

    public int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

    public ExerciseQuestionPresentationDTO getCurrentQuestion() {
        return presentation.getQuestions().get(currentQuestionIndex);
    }

    public boolean isConfirmingSubmission() {
        return confirmingSubmission;
    }

    public boolean isSubmitted() {
        return submitted;
    }

    public void goToQuestion(int index) {
        requireEditable();
        if (index < 0 || index >= presentation.getQuestions().size()) {
            throw new IllegalArgumentException("سوال کا نمبر درست نہیں ہے۔");
        }
        this.currentQuestionIndex = index;
    }

    public void saveMultipleChoiceResponse(int questionId, int selectedOptionId) {
        requireEditable();
        ExerciseQuestionPresentationDTO question = requireQuestion(questionId);
        if (question.getExerciseType() != ExerciseTypeEnum.MULTIPLE_CHOICE) {
            throw new IllegalArgumentException("سوال کی قسم کثیر الانتخابی نہیں ہے۔");
        }
        responses.put(questionId,
                ExerciseQuestionSubmissionDTO.forMultipleChoice(questionId, selectedOptionId));
    }

    public void saveMatchingResponse(int questionId,
            List<ExerciseQuestionSubmissionDTO.MatchingPair> matchingPairs) {
        requireEditable();
        ExerciseQuestionPresentationDTO question = requireQuestion(questionId);
        if (question.getExerciseType() != ExerciseTypeEnum.VOCABULARY_MATCHING) {
            throw new IllegalArgumentException("سوال کی قسم الفاظ کا ملاپ نہیں ہے۔");
        }
        if (matchingPairs == null || matchingPairs.isEmpty()) {
            responses.remove(questionId);
            return;
        }
        responses.put(questionId,
                ExerciseQuestionSubmissionDTO.forMatching(questionId, matchingPairs));
    }

    public void saveTypedResponse(int questionId, String typedAnswer) {
        requireEditable();
        ExerciseQuestionPresentationDTO question = requireQuestion(questionId);
        ExerciseTypeEnum type = question.getExerciseType();
        if (type != ExerciseTypeEnum.SENTENCE_COMPLETION
                && type != ExerciseTypeEnum.TRANSLATION
                && type != ExerciseTypeEnum.PERSIAN_TYPING) {
            throw new IllegalArgumentException("سوال کی قسم تحریری جواب کے لیے نہیں ہے۔");
        }
        if (typedAnswer == null || typedAnswer.trim().isEmpty()) {
            responses.remove(questionId);
            return;
        }
        responses.put(questionId,
                ExerciseQuestionSubmissionDTO.forTypedAnswer(questionId, typedAnswer));
    }

    public void clearResponse(int questionId) {
        requireEditable();
        requireQuestion(questionId);
        responses.remove(questionId);
    }

    public ExerciseQuestionSubmissionDTO getResponse(int questionId) {
        requireQuestion(questionId);
        return responses.getOrDefault(
                questionId,
                ExerciseQuestionSubmissionDTO.unanswered(questionId));
    }

    public List<Integer> getUnansweredQuestionIds() {
        List<Integer> unanswered = new ArrayList<>();
        for (ExerciseQuestionPresentationDTO question : presentation.getQuestions()) {
            if (!responses.containsKey(question.getQuestionId())) {
                unanswered.add(question.getQuestionId());
            }
        }
        return Collections.unmodifiableList(unanswered);
    }

    public List<Integer> requestSubmission() {
        requireEditable();
        this.confirmingSubmission = true;
        return getUnansweredQuestionIds();
    }

    public void cancelSubmission() {
        if (submitted) {
            throw new IllegalStateException("جمع شدہ مشق منسوخ نہیں کی جا سکتی۔");
        }
        this.confirmingSubmission = false;
    }

    public void reopenAfterFailedSubmit() {
        this.submitted = false;
        this.confirmingSubmission = false;
    }

    public ExerciseSubmissionDTO buildSubmission() {
        if (!confirmingSubmission) {
            throw new IllegalStateException("مشق جمع کرانے سے پہلے تصدیق ضروری ہے۔");
        }
        List<ExerciseQuestionSubmissionDTO> allResponses = new ArrayList<>();
        for (ExerciseQuestionPresentationDTO question : presentation.getQuestions()) {
            int qId = question.getQuestionId();
            allResponses.add(responses.getOrDefault(
                    qId,
                    ExerciseQuestionSubmissionDTO.unanswered(qId)));
        }
        this.submitted = true;
        this.confirmingSubmission = false;
        return new ExerciseSubmissionDTO(
                presentation.getExerciseId(),
                presentation.getChapterId(),
                true,
                allResponses);
    }

    private void requireEditable() {
        if (submitted) {
            throw new IllegalStateException("مشق پہلے ہی جمع کرائی جا چکی ہے۔");
        }
        if (confirmingSubmission) {
            throw new IllegalStateException("تصدیق کے دوران جواب تبدیل نہیں کیا جا سکتا۔");
        }
    }

    private ExerciseQuestionPresentationDTO requireQuestion(int questionId) {
        for (ExerciseQuestionPresentationDTO question : presentation.getQuestions()) {
            if (question.getQuestionId() == questionId) {
                return question;
            }
        }
        throw new IllegalArgumentException("سوال اس مشق کا حصہ نہیں ہے۔");
    }
}
