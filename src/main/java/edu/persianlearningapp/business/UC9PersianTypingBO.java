package edu.persianlearningapp.business;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public final class UC9PersianTypingBO implements IUC9PersianTypingBO {
    private static final Pattern BLANK_TEXT = Pattern.compile("\\s*", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern ALLOWED_INPUT = Pattern.compile(
            "[[\\p{IsArabic}&&\\p{L}][\\p{InArabic}&&\\p{M}]"
            + "\\u0640\\u200C\\u200D\\s.,!?؟،؛۔:;«»()'’“”\"/٪%–—…-]*",
            Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern ARABIC_SCRIPT_LETTER = Pattern.compile("[\\p{IsArabic}&&\\p{L}]");

    private final IDALFacade dal;

    public UC9PersianTypingBO(IDALFacade dal) {
        this.dal = Objects.requireNonNull(dal, "DAL facade is required.");
    }

    public static boolean isAllowedInput(String text) {
        return text != null && ALLOWED_INPUT.matcher(text).matches();
    }

    @Override
    public boolean isPersianTypingEnabled(int chapterId) {
        if (chapterId <= 0) {
            throw new BusinessException("درست باب منتخب کریں۔");
        }
        if (dal.findById(chapterId) == null) {
            throw new BusinessException("منتخب باب موجود نہیں ہے۔");
        }
        ExerciseConfigurationDTO configuration = dal.findExerciseConfiguration(chapterId);
        return configuration != null && configuration.getChapterId() == chapterId
                && configuration.hasExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
    }

    @Override
    public List<UC9PersianTypingQuestionDTO> listQuestions(int chapterId) {
        return isPersianTypingEnabled(chapterId)
                ? dal.findPersianTypingQuestionsByChapterId(chapterId)
                : Collections.emptyList();
    }

    @Override
    public UC9PersianTypingQuestionDTO getQuestion(int chapterId, int questionId) {
        requireEnabledChapter(chapterId);
        return requireQuestionInChapter(chapterId, questionId);
    }

    @Override
    public int addQuestion(UC9PersianTypingQuestionDTO question) {
        validateQuestion(question);
        int questionId = dal.insertPersianTypingQuestion(question);
        if (questionId <= 0) {
            throw new BusinessException("سوال محفوظ نہیں ہو سکا۔");
        }
        return questionId;
    }

    @Override
    public void updateQuestion(UC9PersianTypingQuestionDTO question) {
        validateQuestion(question);
        requireQuestionInChapter(question.getChapterId(), question.getQuestionId());
        if (!dal.updatePersianTypingQuestion(question)) {
            throw new BusinessException("سوال کی تبدیلی محفوظ نہیں ہو سکی۔ سوال دوبارہ کھولیں۔");
        }
    }

    @Override
    public void deleteQuestion(int chapterId, int questionId, boolean confirmed) {
        if (!confirmed) {
            return;
        }
        requireEnabledChapter(chapterId);
        requireQuestionInChapter(chapterId, questionId);
        if (!dal.deletePersianTypingQuestion(chapterId, questionId)) {
            throw new BusinessException("سوال حذف نہیں ہو سکا۔ فہرست دوبارہ دیکھیں۔");
        }
    }

    private void requireEnabledChapter(int chapterId) {
        if (!isPersianTypingEnabled(chapterId)) {
            throw new BusinessException("اس باب کے لیے فارسی ٹائپنگ کی مشق فعال کریں۔");
        }
    }

    private UC9PersianTypingQuestionDTO requireQuestionInChapter(int chapterId, int questionId) {
        if (questionId <= 0) {
            throw new BusinessException("فارسی ٹائپنگ کا سوال منتخب کریں۔");
        }
        UC9PersianTypingQuestionDTO question = dal.findPersianTypingQuestionById(chapterId, questionId);
        if (question == null) {
            throw new BusinessException("فارسی ٹائپنگ کا یہ سوال منتخب باب میں موجود نہیں ہے۔");
        }
        return question;
    }

    private void validateQuestion(UC9PersianTypingQuestionDTO question) {
        if (question == null) {
            throw new BusinessException("فارسی ٹائپنگ کا سوال درج کریں۔");
        }
        requireEnabledChapter(question.getChapterId());
        String prompt = question.getPrompt();
        if (prompt == null || BLANK_TEXT.matcher(prompt).matches()) {
            throw new BusinessException("سوال کا متن درج کریں۔");
        }
        requireSupportedText(prompt, "سوال کا متن");
        String model = validateAnswer(question.getModelAnswer(), "نمونہ جواب");

        Set<String> answers = new HashSet<>();
        answers.add(model);
        int position = 0;
        for (UC9AcceptedAlternativeDTO alternative : question.getAlternatives()) {
            position++;
            String label = "متبادل جواب نمبر " + position;
            String normalized = validateAnswer(alternative == null ? null : alternative.getAnswerText(), label);
            if (alternative.getQuestionId() != 0 && alternative.getQuestionId() != question.getQuestionId()) {
                throw new BusinessException(label + " اس سوال سے متعلق نہیں ہے۔");
            }
            if (!answers.add(normalized)) {
                throw new BusinessException(label + " کسی دوسرے قبول شدہ جواب کے برابر ہے۔ مختلف جواب درج کریں۔");
            }
        }
    }

    private String validateAnswer(String text, String label) {
        String normalized = TextNormalizer.normalize(text);
        if (normalized.isEmpty()) {
            throw new BusinessException(label + " درج کریں۔");
        }
        requireSupportedText(text, label);
        return normalized;
    }

    private void requireSupportedText(String text, String label) {
        if (!isAllowedInput(text)) {
            throw new BusinessException(label + " میں صرف فارسی یا اردو عبارت درج کریں۔ ہندسے استعمال نہ کریں۔");
        }
        if (!ARABIC_SCRIPT_LETTER.matcher(text).find()) {
            throw new BusinessException(label + " میں فارسی یا اردو حروف درج کریں۔");
        }
    }
}
