
package edu.persianlearningapp.business;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.QuestionResultDTO;
import edu.persianlearningapp.shared.DTO.QuestionResultStatusEnum;

public class UC11EvaluationBO {

    private final Map<ExerciseTypeEnum, IUC11EvaluationBO> strategies =
            new EnumMap<>(ExerciseTypeEnum.class);

    public UC11EvaluationBO() {

        this(new UC11MultipleChoiceEvaluationBO(),
                new UC11VocabularyMatchingEvaluationBO(),
                new UC11SentenceCompletionEvaluationBO(),
                new UC11TranslationEvaluationBO(),
                new UC11PersianTypingEvaluationBO());
    }

    UC11EvaluationBO(IUC11EvaluationBO... evaluationStrategies) {

        for (IUC11EvaluationBO strategy : evaluationStrategies) {

            if (strategy == null
                    || strategy.getExerciseType() == null
                    || strategies.containsKey(strategy.getExerciseType())) {

                throw new BusinessException(
                        "سوال کی جانچ کا طریقہ درست نہیں ہے۔");
            }

            strategies.put(strategy.getExerciseType(), strategy);
        }
    }

    public List<Integer> getUnansweredQuestionIds(int chapterId,
            List<ExerciseQuestionDTO> questions,
            Map<Integer, ExerciseResponseDTO> responses) {

        validateAttempt(chapterId, questions, responses);

        List<Integer> unansweredIds = new ArrayList<>();

        for (ExerciseQuestionDTO question : questions) {

            ExerciseResponseDTO response =
                    responses.get(question.getQuestionId());

            if (getStrategy(question).isUnanswered(question, response)) {
                unansweredIds.add(question.getQuestionId());
            }
        }

        return unansweredIds;
    }

    public ExerciseResultDTO evaluate(int chapterId,
            List<ExerciseQuestionDTO> questions,
            Map<Integer, ExerciseResponseDTO> responses) {

        validateAttempt(chapterId, questions, responses);

        List<QuestionResultDTO> questionResults = new ArrayList<>();

        double totalScore = 0.0;

        for (ExerciseQuestionDTO question : questions) {

            ExerciseResponseDTO response =
                    responses.get(question.getQuestionId());

            IUC11EvaluationBO strategy = getStrategy(question);

            QuestionResultDTO result =
                    strategy.evaluate(question, response);

            validateResult(question, result,
                    strategy.isUnanswered(question, response));

            questionResults.add(result);

            totalScore += result.getScore();
        }

        double overallScore = totalScore / questions.size();

        return new ExerciseResultDTO(
                chapterId, overallScore, questionResults);
    }

    private IUC11EvaluationBO getStrategy(
            ExerciseQuestionDTO question) {

        IUC11EvaluationBO strategy =
                strategies.get(question.getExerciseType());

        if (strategy == null) {
            throw new BusinessException(
                    "سوال کی جانچ کا طریقہ موجود نہیں ہے۔");
        }

        return strategy;
    }

    private void validateAttempt(int chapterId,
            List<ExerciseQuestionDTO> questions,
            Map<Integer, ExerciseResponseDTO> responses) {

        if (chapterId <= 0) {
            throw new BusinessException(
                    "باب کی شناخت درست نہیں ہے۔");
        }

        if (questions == null || questions.isEmpty()) {
            throw new BusinessException(
                    "اس باب میں کوئی سوال موجود نہیں ہے۔");
        }

        if (responses == null) {
            throw new BusinessException(
                    "جوابات کی معلومات موجود نہیں ہیں۔");
        }

        Set<Integer> questionIds = new HashSet<>();

        for (ExerciseQuestionDTO question : questions) {

            if (question == null
                    || question.getQuestionId() <= 0
                    || question.getChapterId() != chapterId) {

                throw new BusinessException(
                        "سوال منتخب باب سے تعلق نہیں رکھتا یا درست نہیں ہے۔");
            }

            if (!questionIds.add(question.getQuestionId())) {
                throw new BusinessException(
                        "ایک سوال دوبارہ شامل نہیں ہو سکتا۔");
            }

            getStrategy(question);
        }

        if (!questionIds.containsAll(responses.keySet())) {
            throw new BusinessException(
                    "جواب اس مشق کے کسی سوال سے تعلق نہیں رکھتا۔");
        }
    }

    private void validateResult(ExerciseQuestionDTO question,
            QuestionResultDTO result, boolean unanswered) {

        if (result == null
                || result.getQuestionId() != question.getQuestionId()
                || result.getExerciseType() != question.getExerciseType()
                || result.getStatus() == null
                || !Double.isFinite(result.getScore())
                || result.getScore() < 0.0
                || result.getScore() > 100.0
                || (unanswered && (result.getScore() != 0.0
                        || result.getStatus()
                            != QuestionResultStatusEnum.UNANSWERED))
                || (!unanswered && result.getStatus()
                        == QuestionResultStatusEnum.UNANSWERED)) {

            throw new BusinessException(
                    "سوال کی جانچ کا نتیجہ درست نہیں ہے۔");
        }
    }
}
