
package edu.persianlearningapp.business;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import edu.persianlearningapp.shared.DTO.ExerciseChoiceDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

public final class ExerciseDTOMapper
        implements IExerciseDTOMapper {

    private static final SecureRandom RANDOM =
            new SecureRandom();

    @Override
    public ExercisePresentationDTO toPresentation(
            String exerciseId,
            int chapterId,
            String chapterTitle,
            List<ExerciseQuestionDTO> questions) {

        require(exerciseId != null
                && !exerciseId.trim().isEmpty()
                && chapterId > 0
                && chapterTitle != null
                && questions != null
                && !questions.isEmpty());

        Set<Integer> ids = new HashSet<>();
        Set<Integer> orders = new HashSet<>();

        List<ExerciseQuestionPresentationDTO> result =
                new ArrayList<>();

        for (ExerciseQuestionDTO question : questions) {

            require(question != null
                    && question.getChapterId() == chapterId
                    && question.getQuestionId() > 0
                    && ids.add(question.getQuestionId())
                    && question.getDisplayOrder() > 0
                    && orders.add(question.getDisplayOrder())
                    && question.getPrompt() != null
                    && question.getExerciseType() != null);

            result.add(mapQuestion(question));
        }

        result.sort(Comparator.comparingInt(
                ExerciseQuestionPresentationDTO::getDisplayOrder));

        return new ExercisePresentationDTO(
                exerciseId, chapterId, chapterTitle, result);
    }

    private ExerciseQuestionPresentationDTO mapQuestion(
            ExerciseQuestionDTO question) {

        int id = question.getQuestionId();
        int chapter = question.getChapterId();
        int order = question.getDisplayOrder();
        String prompt = question.getPrompt();

        switch (question.getExerciseType()) {

        case MULTIPLE_CHOICE:

            require(question instanceof
                    UC5MultipleChoiceQuestionDTO);

            List<UC5AnswerOptionDTO> options =
                    new ArrayList<>(
                            ((UC5MultipleChoiceQuestionDTO)
                                    question).getOptions());

            List<ExerciseChoiceDTO> choices =
                    new ArrayList<>();

            for (UC5AnswerOptionDTO option : options) {

                require(option != null
                        && option.getOptionText() != null);
            }

            options.sort(Comparator.comparingInt(
                    UC5AnswerOptionDTO::getDisplayOrder));

            for (UC5AnswerOptionDTO option : options) {

                choices.add(new ExerciseChoiceDTO(
                        option.getOptionId(),
                        option.getOptionText()));
            }

            require(choices.size() >= 2);

            indexChoices(choices);

            return ExerciseQuestionPresentationDTO
                    .forMultipleChoice(
                            id, chapter, prompt, order, choices);

        case VOCABULARY_MATCHING:

            require(question instanceof
                    UC6VocabularyMatchingQuestionDTO);

            List<UC6MatchingPairDTO> pairs =
                    new ArrayList<>(
                            ((UC6VocabularyMatchingQuestionDTO)
                                    question).getPairs());

            for (UC6MatchingPairDTO pair : pairs) {

                require(pair != null
                        && pair.getLeftText() != null
                        && pair.getRightText() != null);
            }

            pairs.sort(Comparator.comparingInt(
                    UC6MatchingPairDTO::getDisplayOrder));

            List<ExerciseChoiceDTO> left =
                    new ArrayList<>();

            List<ExerciseChoiceDTO> right =
                    new ArrayList<>();

            List<String> rightTexts =
                    new ArrayList<>();

            for (UC6MatchingPairDTO pair : pairs) {

                left.add(new ExerciseChoiceDTO(
                        left.size() + 1,
                        pair.getLeftText()));

                rightTexts.add(pair.getRightText());
            }

            require(left.size() >= 2);

            Collections.shuffle(rightTexts, RANDOM);

            for (String text : rightTexts) {

                right.add(new ExerciseChoiceDTO(
                        left.size() + right.size() + 1,
                        text));
            }

            return ExerciseQuestionPresentationDTO
                    .forMatching(
                            id, chapter, prompt,
                            order, left, right);

        case SENTENCE_COMPLETION:
        case TRANSLATION:
        case PERSIAN_TYPING:

            return ExerciseQuestionPresentationDTO
                    .forTypedAnswer(
                            id,
                            chapter,
                            question.getExerciseType(),
                            prompt,
                            order);

        default:
            throw invalid();
        }
    }

    @Override
    public Map<Integer, ExerciseResponseDTO> toResponses(
            ExercisePresentationDTO presentation,
            ExerciseSubmissionDTO submission) {

        require(presentation != null
                && submission != null
                && submission.isConfirmed()
                && Objects.equals(
                        presentation.getExerciseId(),
                        submission.getExerciseId())
                && presentation.getChapterId()
                        == submission.getChapterId()
                && submission.getResponses() != null);

        Map<Integer, ExerciseQuestionPresentationDTO> questions =
                new LinkedHashMap<>();

        for (ExerciseQuestionPresentationDTO question
                : presentation.getQuestions()) {

            require(question != null
                    && question.getChapterId()
                        == presentation.getChapterId()
                    && !questions.containsKey(
                            question.getQuestionId()));

            questions.put(
                    question.getQuestionId(), question);
        }

        Map<Integer, ExerciseResponseDTO> responses =
                new LinkedHashMap<>();

        for (ExerciseQuestionSubmissionDTO response
                : submission.getResponses()) {

            require(response != null);

            int id = response.getQuestionId();

            require(questions.containsKey(id)
                    && !responses.containsKey(id));

            responses.put(id,
                    mapResponse(questions.get(id), response));
        }

        require(responses.size() == questions.size());

        Map<Integer, ExerciseResponseDTO> ordered =
                new LinkedHashMap<>();

        for (Integer id : questions.keySet()) {

            ordered.put(id, responses.get(id));
        }

        return Collections.unmodifiableMap(ordered);
    }

    private ExerciseResponseDTO mapResponse(
            ExerciseQuestionPresentationDTO question,
            ExerciseQuestionSubmissionDTO response) {

        Integer optionId =
                response.getSelectedOptionId();

        String text = response.getTypedAnswer();

        List<ExerciseQuestionSubmissionDTO.MatchingPair> pairs =
                response.getMatchingPairs();

        require(pairs != null);

        switch (question.getExerciseType()) {

        case MULTIPLE_CHOICE:

            require(text == null && pairs.isEmpty());

            if (optionId == null) {
                return ExerciseResponseDTO.unanswered();
            }

            require(indexChoices(question.getOptions())
                    .containsKey(optionId));

            return ExerciseResponseDTO
                    .forMultipleChoice(optionId);

        case VOCABULARY_MATCHING:

            require(optionId == null && text == null);

            Map<Integer, String> left =
                    indexChoices(question.getLeftChoices());

            Map<Integer, String> right =
                    indexChoices(question.getRightChoices());

            Set<Integer> usedLeft = new HashSet<>();
            Set<Integer> usedRight = new HashSet<>();

            List<ExerciseResponseDTO.MatchingPair> mapped =
                    new ArrayList<>();

            for (ExerciseQuestionSubmissionDTO.MatchingPair pair
                    : pairs) {

                require(pair != null
                        && left.containsKey(
                                pair.getLeftChoiceId())
                        && right.containsKey(
                                pair.getRightChoiceId())
                        && usedLeft.add(
                                pair.getLeftChoiceId())
                        && usedRight.add(
                                pair.getRightChoiceId()));

                mapped.add(
                        new ExerciseResponseDTO.MatchingPair(
                                left.get(pair.getLeftChoiceId()),
                                right.get(pair.getRightChoiceId())));
            }

            return ExerciseResponseDTO.forMatching(mapped);

        case SENTENCE_COMPLETION:
        case TRANSLATION:
        case PERSIAN_TYPING:

            require(optionId == null && pairs.isEmpty());

            if (!UC11ExerciseAttemptBO
                    .isAllowedTypedAnswer(text)) {

                throw new BusinessException(
                        "جواب صرف فارسی یا اردو رسم الخط میں لکھیں۔");
            }

            return text == null
                    ? ExerciseResponseDTO.unanswered()
                    : ExerciseResponseDTO.forTypedAnswer(text);

        default:
            throw invalid();
        }
    }

    private Map<Integer, String> indexChoices(
            List<ExerciseChoiceDTO> choices) {

        require(choices != null);

        Map<Integer, String> result = new HashMap<>();

        for (ExerciseChoiceDTO choice : choices) {

            require(choice != null
                    && choice.getChoiceId() > 0
                    && choice.getText() != null
                    && !result.containsKey(
                            choice.getChoiceId()));

            result.put(
                    choice.getChoiceId(),
                    choice.getText());
        }

        return result;
    }

    private void require(boolean condition) {

        if (!condition) {
            throw invalid();
        }
    }

    private BusinessException invalid() {

        return new BusinessException(
                "مشق یا جمع کیے گئے جواب کی معلومات درست نہیں ہیں۔");
    }
}
