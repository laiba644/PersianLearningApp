
package edu.persianlearningapp.business;
import edu.persianlearningapp.DTO.UC11PersianTypingReadDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class UC11ExerciseAttemptBO implements IUC11ExerciseAttemptBO {

    public enum Phase {
        IN_PROGRESS,
        CONFIRMATION,
        EVALUATING,
        COMPLETED
    }

    private final int chapterId;

    private final List<ExerciseQuestionDTO> questions;

    private final Map<Integer, ExerciseResponseDTO> responses =
            new LinkedHashMap<>();

    private final UC11EvaluationBO evaluator;

    private int currentQuestionIndex;

    private ExerciseResultDTO result;

    private AttemptState state;

    public UC11ExerciseAttemptBO(int chapterId,
            List<ExerciseQuestionDTO> questions) {

        this(chapterId, questions, new UC11EvaluationBO());
    }

    UC11ExerciseAttemptBO(int chapterId,
            List<ExerciseQuestionDTO> questions,
            UC11EvaluationBO evaluator) {

        if (evaluator == null || chapterId <= 0
                || questions == null || questions.isEmpty()) {

            throw new BusinessException(
                    "اس باب میں کوئی درست مشق موجود نہیں ہے۔");
        }

        this.chapterId = chapterId;
        this.evaluator = evaluator;

        List<ExerciseQuestionDTO> orderedQuestions =
                new ArrayList<>();

        for (ExerciseQuestionDTO question : questions) {
            orderedQuestions.add(copyQuestion(question));
        }

        Set<Integer> orders = new HashSet<>();

        // Validate IDs, chapter ownership and registered strategies.
        evaluator.getUnansweredQuestionIds(
                chapterId, orderedQuestions, responses);

        for (ExerciseQuestionDTO question : orderedQuestions) {

            if (question.getDisplayOrder() <= 0
                    || !orders.add(question.getDisplayOrder())) {

                throw new BusinessException(
                        "سوالات کی ترتیب درست نہیں ہے۔");
            }
        }

        orderedQuestions.sort(Comparator.comparingInt(
                ExerciseQuestionDTO::getDisplayOrder));

        this.questions =
                Collections.unmodifiableList(orderedQuestions);

        this.state = new UC11InProgressState();
    }
    

private ExerciseQuestionDTO copyQuestion(
        ExerciseQuestionDTO question) {

    if (question == null || isBlank(question.getPrompt())) {
        throw invalidQuestion();
    }

    int id = question.getQuestionId();
    int chapter = question.getChapterId();
    int order = question.getDisplayOrder();
    String prompt = question.getPrompt();

    if (question instanceof UC5MultipleChoiceQuestionDTO) {

        UC5MultipleChoiceQuestionDTO source =
                (UC5MultipleChoiceQuestionDTO) question;

        UC5MultipleChoiceQuestionDTO copy =
                new UC5MultipleChoiceQuestionDTO.Builder()
                        .questionId(id)
                        .chapterId(chapter)
                        .prompt(prompt)
                        .displayOrder(order)
                        .build();

        Set<Short> ids = new HashSet<>();
        Set<Short> orders = new HashSet<>();
        Set<String> texts = new HashSet<>();

        int correctCount = 0;

        for (UC5AnswerOptionDTO option : source.getOptions()) {

            if (option == null
                    || isBlank(option.getOptionText())
                    || option.getOptionId() <= 0
                    || !ids.add(option.getOptionId())
                    || option.getDisplayOrder() <= 0
                    || !orders.add(option.getDisplayOrder())
                    || !texts.add(option.getOptionText().trim())) {

                throw invalidQuestion();
            }

            if (option.isCorrect()) {
                correctCount++;
            }

            copy.addOption(new UC5AnswerOptionDTO(
                    option.getOptionId(),
                    option.getOptionText(),
                    option.getDisplayOrder(),
                    option.isCorrect()));
        }

        if (copy.getOptions().size() < 2 || correctCount != 1) {
            throw invalidQuestion();
        }

        return copy;
    }

    if (question instanceof UC6VocabularyMatchingQuestionDTO) {

        UC6VocabularyMatchingQuestionDTO source =
                (UC6VocabularyMatchingQuestionDTO) question;

        UC6VocabularyMatchingQuestionDTO copy =
                new UC6VocabularyMatchingQuestionDTO(
                        id, chapter, prompt, order);

        Set<String> leftTexts = new HashSet<>();
        Set<String> rightTexts = new HashSet<>();
        Set<Integer> orders = new HashSet<>();

        for (UC6MatchingPairDTO pair : source.getPairs()) {

            if (pair == null
                    || isBlank(pair.getLeftText())
                    || isBlank(pair.getRightText())
                    || !leftTexts.add(pair.getLeftText())
                    || !rightTexts.add(pair.getRightText())
                    || pair.getDisplayOrder() <= 0
                    || !orders.add(pair.getDisplayOrder())) {

                throw invalidQuestion();
            }

            copy.addPair(new UC6MatchingPairDTO(
                    pair.getPairId(),
                    pair.getLeftText(),
                    pair.getRightText(),
                    pair.getDisplayOrder()));
        }

        if (copy.getPairs().size()
                < UC6VocabularyMatchingBO.MIN_PAIRS) {

            throw invalidQuestion();
        }

        return copy;
    }

    if (question instanceof UC7SentenceCompletionQuestionDTO) {

        UC7SentenceCompletionQuestionDTO source =
                (UC7SentenceCompletionQuestionDTO) question;

        validateModelAnswer(source.getModelCompletion());

        UC7SentenceCompletionQuestionDTO copy =
                new UC7SentenceCompletionQuestionDTO(
                        id, chapter, prompt,
                        source.getModelCompletion(), order);

        copy.setAlternatives(copyAlternatives(
                id, source.getAlternatives()));

        return copy;
    }

    if (question instanceof UC8TranslationQuestionDTO) {

        UC8TranslationQuestionDTO source =
                (UC8TranslationQuestionDTO) question;

        validateModelAnswer(source.getModelTranslation());

        UC8TranslationQuestionDTO copy =
                new UC8TranslationQuestionDTO(
                        id, chapter, prompt,
                        source.getModelTranslation(), order);

        copy.setAlternatives(copyAlternatives(
                id, source.getAlternatives()));

        return copy;
    }

    if (question instanceof UC11PersianTypingReadDTO) {

        UC11PersianTypingReadDTO source =
                (UC11PersianTypingReadDTO) question;

        validateModelAnswer(source.getModelAnswer());

        Set<String> answers = new HashSet<>();

        answers.add(TextNormalizer.normalize(
                source.getModelAnswer()));

        for (String alternative : source.getAlternatives()) {

            validateModelAnswer(alternative);

            if (!answers.add(
                    TextNormalizer.normalize(alternative))) {

                throw invalidQuestion();
            }
        }

        return new UC11PersianTypingReadDTO(
                id, chapter, prompt, order,
                source.getModelAnswer(),
                source.getAlternatives());
    }

    throw invalidQuestion();
}

private List<UC7UC8AcceptedAlternative> copyAlternatives(
        int questionId,
        List<UC7UC8AcceptedAlternative> alternatives) {

    List<UC7UC8AcceptedAlternative> copies =
            new ArrayList<>();

    for (UC7UC8AcceptedAlternative alternative : alternatives) {

        if (alternative == null
                || alternative.getQuestionId() != questionId) {

            throw invalidQuestion();
        }

        validateModelAnswer(alternative.getAnswerText());

        copies.add(new UC7UC8AcceptedAlternative(
                alternative.getAlternativeId(),
                questionId,
                alternative.getAnswerText(),
                alternative.getDisplayOrder()));
    }

    return copies;
}

private void validateModelAnswer(String answer) {

    if (TextNormalizer.normalize(answer).isEmpty()) {
        throw invalidQuestion();
    }
}

private boolean isBlank(String text) {

    return text == null || text.codePoints().allMatch(c ->
            Character.isWhitespace(c)
            || Character.isSpaceChar(c));
}

private BusinessException invalidQuestion() {

    return new BusinessException(
            "اس مشق میں ایک یا زیادہ سوالات کی معلومات درست نہیں ہیں۔");
}


    public int getChapterId() {
        return chapterId;
    }

    @Override
    public List<ExerciseQuestionDTO> getQuestions() {

        List<ExerciseQuestionDTO> copies = new ArrayList<>();

        for (ExerciseQuestionDTO question : questions) {
            copies.add(copyQuestion(question));
        }

        return Collections.unmodifiableList(copies);
    }

    @Override
    public ExerciseQuestionDTO getCurrentQuestion() {

        return copyQuestion(questions.get(currentQuestionIndex));
    }

    public int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

//    public ExerciseQuestionDTO getCurrentQuestion() {
//        return questions.get(currentQuestionIndex);
//    }

    public Phase getPhase() {
        return state.phase;
    }

    public ExerciseResultDTO getResult() {
        return result;
    }

    public ExerciseResponseDTO getResponse(int questionId) {

        requireQuestion(questionId);

        return responses.getOrDefault(
                questionId, ExerciseResponseDTO.unanswered());
    }

    public List<Integer> getUnansweredQuestionIds() {

        return Collections.unmodifiableList(
                evaluator.getUnansweredQuestionIds(
                        chapterId, questions, responses));
    }

    public void saveResponse(int questionId,
            ExerciseResponseDTO response) {

        state.saveResponse(questionId, response);
    }

    public void goToQuestion(int questionIndex) {
        state.goToQuestion(questionIndex);
    }

    public List<Integer> requestSubmission() {
        return state.requestSubmission();
    }

    public void cancelSubmission() {
        state.cancelSubmission();
    }

    public ExerciseResultDTO confirmSubmission() {
        return state.confirmSubmission();
    }

    private ExerciseQuestionDTO requireQuestion(int questionId) {

        for (ExerciseQuestionDTO question : questions) {

            if (question.getQuestionId() == questionId) {
                return question;
            }
        }

        throw new BusinessException(
                "سوال اس مشق کا حصہ نہیں ہے۔");
    }

    private void storeResponse(int questionId,
            ExerciseResponseDTO response) {

        ExerciseTypeEnum type = requireQuestion(questionId)
                .getExerciseType();

        if (response == null
                || (type != ExerciseTypeEnum.MULTIPLE_CHOICE
                        && response.getSelectedOptionId() != null)
                || (type != ExerciseTypeEnum.VOCABULARY_MATCHING
                        && !response.getMatchingPairs().isEmpty())
                || ((type == ExerciseTypeEnum.MULTIPLE_CHOICE
                        || type == ExerciseTypeEnum.VOCABULARY_MATCHING)
                        && response.getTypedAnswer() != null)) {

            throw new BusinessException(
                    "جواب سوال کی قسم کے مطابق نہیں ہے۔");
        }

        if (!isAllowedTypedAnswer(response.getTypedAnswer())) {

            throw new BusinessException(
                    "جواب صرف فارسی یا اردو رسم الخط میں لکھیں۔");
        }

        responses.put(questionId, response);
    }

    private void moveToQuestion(int index) {

        if (index < 0 || index >= questions.size()) {

            throw new BusinessException(
                    "سوال نمبر درست نہیں ہے۔");
        }

        currentQuestionIndex = index;
    }
    

public static boolean isAllowedTypedAnswer(String text) {

    return text == null || text.codePoints().allMatch(cp -> {

        int category = Character.getType(cp);

        Character.UnicodeScript script =
                Character.UnicodeScript.of(cp);

        if (Character.isLetter(cp)) {
            return script == Character.UnicodeScript.ARABIC;
        }

        if (category == Character.NON_SPACING_MARK
                || category == Character.COMBINING_SPACING_MARK
                || category == Character.ENCLOSING_MARK) {

            return script == Character.UnicodeScript.ARABIC
                    || script == Character.UnicodeScript.INHERITED;
        }

        return Character.isDigit(cp)
                || Character.isWhitespace(cp)
                || Character.isSpaceChar(cp)
                || cp == 0x200C || cp == 0x200D
                || category == Character.CONNECTOR_PUNCTUATION
                || category == Character.DASH_PUNCTUATION
                || category == Character.START_PUNCTUATION
                || category == Character.END_PUNCTUATION
                || category == Character.INITIAL_QUOTE_PUNCTUATION
                || category == Character.FINAL_QUOTE_PUNCTUATION
                || category == Character.OTHER_PUNCTUATION;
    });
}


    // Common base class for all attempt states.
    private abstract class AttemptState
            implements IUC11ExerciseAttemptState {

        private final Phase phase;

        AttemptState(Phase phase) {
            this.phase = phase;
        }
    }

    // State 1: Exercise is active.
    private final class UC11InProgressState
            extends AttemptState {

        UC11InProgressState() {
            super(Phase.IN_PROGRESS);
        }

        @Override
        public void saveResponse(int questionId,
                ExerciseResponseDTO response) {

            storeResponse(questionId, response);
        }

        @Override
        public void goToQuestion(int questionIndex) {

            moveToQuestion(questionIndex);
        }

        @Override
        public List<Integer> requestSubmission() {

            List<Integer> unansweredIds =
                    getUnansweredQuestionIds();

            Map<Integer, ExerciseResponseDTO> snapshot =
                    Collections.unmodifiableMap(
                            new LinkedHashMap<>(responses));

            state = new UC11ConfirmationState(snapshot);

            return unansweredIds;
        }
    }

    // State 2: Waiting for submission confirmation.
    private final class UC11ConfirmationState
            extends AttemptState {

        private final Map<Integer, ExerciseResponseDTO> snapshot;

        UC11ConfirmationState(
                Map<Integer, ExerciseResponseDTO> snapshot) {

            super(Phase.CONFIRMATION);

            this.snapshot = snapshot;
        }

        @Override
        public void cancelSubmission() {

            state = new UC11InProgressState();
        }

        @Override
        public ExerciseResultDTO confirmSubmission() {

            state = new UC11EvaluatingState();

            try {

                ExerciseResultDTO completedResult =
                        evaluator.evaluate(
                                chapterId, questions, snapshot);

                if (completedResult == null
                        || completedResult.getChapterId() != chapterId
                        || completedResult.getQuestionResults().size()
                                != questions.size()) {

                    throw new BusinessException(
                            "مشق کا نتیجہ نامکمل ہے۔");
                }

                result = completedResult;

                state = new UC11CompletedState();

                return result;

            } catch (RuntimeException e) {

                result = null;

                state = new UC11InProgressState();

                throw new BusinessException(
                        "مشق کی جانچ مکمل نہیں ہو سکی۔ آپ کے جوابات محفوظ ہیں۔",
                        e);
            }
        }
    }

    // State 3: Confirmed responses are being evaluated.
    private final class UC11EvaluatingState
            extends AttemptState {

        UC11EvaluatingState() {
            super(Phase.EVALUATING);
        }
    }

    // State 4: Evaluation completed successfully.
    private final class UC11CompletedState
            extends AttemptState {

        UC11CompletedState() {
            super(Phase.COMPLETED);
        }
    }
}
