package edu.persianlearningapp.business;

import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

import java.text.Normalizer;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class UC8TranslationBO implements IUC8TranslationBO {
    private final IDALFacade dal;
    private static final Pattern LETTER = Pattern.compile("[\\p{IsArabic}&&\\p{L}]");
    private static final Pattern TEXT = Pattern.compile(
            "(?:[\\p{IsArabic}&&\\p{L}]|[\\u064B-\\u065F\\u0670\\u200C\\u200D"
            + "0-9۰-۹٠-٩\\p{Zs}\\n\\r\\t.,!?؟،؛۔:;«»()'’“”\"/٪%-])+");

    public UC8TranslationBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }

    @Override
    public boolean isTranslationEnabled(int chapterId) {
        if (chapterId <= 0 || dal.findById(chapterId) == null) {
            throw new BusinessException("موجودہ باب منتخب کریں۔");
        }
        return dal.findExerciseConfiguration(chapterId).hasExerciseType(ExerciseTypeEnum.TRANSLATION);
    }

    @Override
    public List<UC8TranslationQuestionDTO> listQuestions(int chapterId) {
        if (!isTranslationEnabled(chapterId)) {
            return Collections.emptyList();
        }
        return dal.findTranslationsByChapterId(chapterId);
    }

    @Override
    public UC8TranslationQuestionDTO getQuestion(int questionId) {
        if (questionId <= 0) {
            throw new BusinessException("سوال منتخب کریں۔");
        }
        UC8TranslationQuestionDTO question = dal.findTranslationById(questionId);
        if (question == null) {
            throw new BusinessException("ترجمے کا سوال موجود نہیں ہے۔");
        }
        return question;
    }

    @Override
    public int addQuestion(UC8TranslationQuestionDTO question) {
        validateQuestion(question);
        return dal.insertTranslation(question);
    }

    @Override
    public void updateQuestion(UC8TranslationQuestionDTO question) {
        validateQuestion(question);
        requireQuestionInChapter(question.getChapterId(), question.getQuestionId());
        if (!dal.updateTranslation(question)) {
            throw new BusinessException("سوال کی تبدیلی محفوظ نہیں ہو سکی۔");
        }
    }

    @Override
    public void deleteQuestion(int chapterId, int questionId, boolean confirmed) {
        if (!confirmed) {
            return;
        }
        requireQuestionInChapter(chapterId, questionId);
        if (!dal.deleteTranslation(chapterId, questionId)) {
            throw new BusinessException("سوال حذف نہیں ہو سکا۔");
        }
    }

    private void requireQuestionInChapter(int chapterId, int questionId) {
        if (getQuestion(questionId).getChapterId() != chapterId) {
            throw new BusinessException("منتخب باب کا سوال منتخب کریں۔");
        }
    }

    private void validateQuestion(UC8TranslationQuestionDTO question) {
        if (question == null) {
            throw new IllegalArgumentException("ترجمے کا سوال درج کریں۔");
        }
        String model = validateText(question.getModelTranslation(), "نمونہ ترجمہ");
        validateText(question.getSourceText(), "اصل عبارت");

        Set<String> answers = new HashSet<String>();
        answers.add(model);
        for (UC7UC8AcceptedAlternative alternative : question.getAlternatives()) {
            String text = alternative == null ? null : alternative.getAnswerText();
            if (!answers.add(validateText(text, "متبادل ترجمہ"))) {
                throw new IllegalArgumentException("متبادل ترجمہ پہلے سے موجود ہے۔ مختلف ترجمہ درج کریں۔");
            }
        }
        if (!isTranslationEnabled(question.getChapterId())) {
            throw new BusinessException("اس باب کے لیے ترجمے کی مشق فعال کریں۔");
        }
    }

    private String validateText(String text, String field) {
        if (text == null || !TEXT.matcher(text).matches() || !LETTER.matcher(text).find()) {
            throw new IllegalArgumentException(field + " میں فارسی یا اردو عبارت درج کریں۔");
        }
        return Normalizer.normalize(text.trim(), Normalizer.Form.NFC);
    }
}
