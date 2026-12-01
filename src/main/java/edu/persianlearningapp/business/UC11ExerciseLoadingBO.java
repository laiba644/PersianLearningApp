
package edu.persianlearningapp.business;

import java.util.ArrayList;
import java.util.List;

import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.IUC11PersianTypingReadDAO;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;

public class UC11ExerciseLoadingBO implements IUC11ExerciseLoadingBO {

    private final IDALFacade dal;

    private final IUC11PersianTypingReadDAO persianTypingDAO;

    public UC11ExerciseLoadingBO(IDALFacade dal) {
        this(dal, dal == null ? null : dal::findPersianTypingByChapterId);
    }

    public UC11ExerciseLoadingBO(IDALFacade dal,
            IUC11PersianTypingReadDAO persianTypingDAO) {

        if (dal == null) {
            throw new BusinessException(
                    "معلومات تک رسائی ممکن نہیں ہے۔");
        }

        this.dal = dal;
        this.persianTypingDAO = persianTypingDAO;
    }

    @Override
    public IUC11ExerciseAttemptBO startExercise(int chapterId) {

        if (chapterId <= 0) {
            throw new BusinessException(
                    "درست باب منتخب کریں۔");
        }

        try {

            if (dal.findById(chapterId) == null) {
                throw new BusinessException(
                        "منتخب باب موجود نہیں ہے۔");
            }

            ExerciseConfigurationDTO configuration =
                    dal.findExerciseConfiguration(chapterId);

            if (configuration == null
                    || configuration.getChapterId() != chapterId
                    || configuration.getSelectedTypes().isEmpty()) {

                throw new BusinessException(
                        "اس باب میں کوئی مشق ترتیب نہیں دی گئی۔");
            }

            List<ExerciseQuestionDTO> questions =
                    new ArrayList<>();

            if (configuration.hasExerciseType(
                    ExerciseTypeEnum.MULTIPLE_CHOICE)) {

                addQuestions(questions,
                        dal.findQuestionsByChapterId(chapterId),
                        chapterId,
                        ExerciseTypeEnum.MULTIPLE_CHOICE);
            }

            if (configuration.hasExerciseType(
                    ExerciseTypeEnum.VOCABULARY_MATCHING)) {

                addQuestions(questions,
                        dal.findVocabularyMatchingByChapterId(chapterId),
                        chapterId,
                        ExerciseTypeEnum.VOCABULARY_MATCHING);
            }

            if (configuration.hasExerciseType(
                    ExerciseTypeEnum.SENTENCE_COMPLETION)) {

                addQuestions(questions,
                        dal.findByChapterId(chapterId),
                        chapterId,
                        ExerciseTypeEnum.SENTENCE_COMPLETION);
            }

            if (configuration.hasExerciseType(
                    ExerciseTypeEnum.TRANSLATION)) {

                addQuestions(questions,
                        dal.findTranslationsByChapterId(chapterId),
                        chapterId,
                        ExerciseTypeEnum.TRANSLATION);
            }

            if (configuration.hasExerciseType(
                    ExerciseTypeEnum.PERSIAN_TYPING)) {

                if (persianTypingDAO == null) {
                    throw new BusinessException(
                            "فارسی ٹائپنگ کے سوالات دستیاب نہیں ہیں۔");
                }

                addQuestions(questions,
                        persianTypingDAO.findPersianTypingByChapterId(
                                chapterId),
                        chapterId,
                        ExerciseTypeEnum.PERSIAN_TYPING);
            }

            if (questions.isEmpty()) {

                throw new BusinessException(
                        "اس باب میں کوئی سوال موجود نہیں ہے۔");
            }

            return new UC11ExerciseAttemptBO(
                    chapterId, questions);

        } catch (DataAccessException e) {

            throw new BusinessException(
                    "مشق کے سوالات لوڈ نہیں ہو سکے۔", e);
        }
    }

    private void addQuestions(
            List<ExerciseQuestionDTO> questions,
            List<? extends ExerciseQuestionDTO> loadedQuestions,
            int chapterId,
            ExerciseTypeEnum expectedType) {

        if (loadedQuestions == null) {

            throw new BusinessException(
                    "سوالات کی معلومات موجود نہیں ہیں۔");
        }

        for (ExerciseQuestionDTO question : loadedQuestions) {

            if (question == null
                    || question.getQuestionId() <= 0
                    || question.getChapterId() != chapterId
                    || question.getExerciseType() != expectedType
                    || question.getPrompt() == null
                    || question.getPrompt().trim().isEmpty()
                    || question.getDisplayOrder() <= 0) {

                throw new BusinessException(
                        "سوال کی معلومات درست نہیں ہیں۔");
            }

            questions.add(question);
        }
    }
}
