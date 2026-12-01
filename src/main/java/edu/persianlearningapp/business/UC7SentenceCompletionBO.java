
package edu.persianlearningapp.business;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;

public class UC7SentenceCompletionBO implements IUC7SentenceCompletionBO {

    private final IDALFacade dal;
    

    public UC7SentenceCompletionBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade cannot be null.");
        }
        this.dal = dal;
    }

    @Override
    public int addQuestion(UC7SentenceCompletionQuestionDTO question) {
        validateQuestion(question);
        requireExistingChapter(question.getChapterId());
        requireSentenceCompletionEnabled(question.getChapterId());
        return dal.insert(question);
    }

    @Override
    public void updateQuestion(UC7SentenceCompletionQuestionDTO question) {
        validateQuestion(question);
        requireExistingChapter(question.getChapterId());
        requireSentenceCompletionEnabled(question.getChapterId());
        requireQuestionInChapter(
                question.getChapterId(),
                question.getQuestionId()
        );

        boolean updated = dal.update(question);

        if (!updated) {
            throw new BusinessException("سوال کو اپ ڈیٹ نہیں کیا جا سکا۔");
        }
    }

    @Override
    public void deleteQuestion(
            int chapterId,
            int questionId,
            boolean confirmed) {

        if (!confirmed) {
            return;
        }

        requireExistingChapter(chapterId);
        requireQuestionInChapter(chapterId, questionId);

        boolean deleted = dal.deleteSentenceCompletion(
                chapterId,
                questionId
        );

        if (!deleted) {
            throw new BusinessException("سوال حذف نہیں کیا جا سکا۔");
        }
    }

    @Override
    public List<UC7SentenceCompletionQuestionDTO> listQuestions(int chapterId) {

        requireExistingChapter(chapterId);
        requireSentenceCompletionEnabled(chapterId);

        return dal.findByChapterId(chapterId);
    }
    @Override
    public UC7SentenceCompletionQuestionDTO getQuestion(int questionId) {
        if (questionId <= 0) {
            throw new BusinessException("سوال کی شناخت درست نہیں ہے۔");
        }

        UC7SentenceCompletionQuestionDTO question =
                dal.findSentenceCompletionById(questionId);

        if (question == null) {
            throw new BusinessException("سوال موجود نہیں ہے۔");
        }

        return question;
    }



private void validateQuestion(UC7SentenceCompletionQuestionDTO question) {

    if (question == null) {
        throw new BusinessException("سوال کی معلومات فراہم کریں۔");
    }

    String sentence = trim(question.getIncompleteSentence());
    String modelCompletion = trim(question.getModelCompletion());

    if (sentence.isEmpty()) {
        throw new BusinessException("نامکمل جملہ خالی نہیں ہو سکتا۔");
    }

    if (!containsMissingPosition(sentence)) {
        throw new BusinessException(
                "جملے میں خالی جگہ واضح طور پر نشان زد کریں۔");
    }

    if (modelCompletion.isEmpty()) {
        throw new BusinessException("درست جواب فراہم کرنا ضروری ہے۔");
    }

    // Validate Persian text
    String sentenceWithoutMarker = sentence
            .replace("____", "")
            .replaceAll("(?i)\\[blank\\]|\\{blank\\}", "");

    validatePersianText(sentenceWithoutMarker, "نامکمل جملہ");
    validatePersianText(modelCompletion, "درست جواب");

    question.setIncompleteSentence(sentence);
    question.setModelCompletion(modelCompletion);

    validateAlternatives(question.getAlternatives());
}


private void validatePersianText(String text, String fieldName) {

    boolean hasArabicLetter = false;

    for (int i = 0; i < text.length();) {

        int codePoint = text.codePointAt(i);

        if (Character.isLetter(codePoint)) {

            Character.UnicodeScript script =
                    Character.UnicodeScript.of(codePoint);

            if (script != Character.UnicodeScript.ARABIC) {
                throw new BusinessException(
                        fieldName + " صرف فارسی رسم الخط میں ہونا چاہیے۔"
                );
            }

            hasArabicLetter = true;
        }

        i += Character.charCount(codePoint);
    }

    if (!hasArabicLetter) {
        throw new BusinessException(
                fieldName + " میں فارسی حروف ہونا ضروری ہیں۔"
        );
    }
}



    private void validateAlternatives(
            List<UC7UC8AcceptedAlternative> alternatives) {

        if (alternatives == null) {
            return;
        }

        Set<String> uniqueAnswers = new HashSet<String>();

        for (UC7UC8AcceptedAlternative alternative : alternatives) {

            if (alternative == null) {
                throw new BusinessException(
                        "متبادل جواب درست فراہم کریں۔");
            }

            String answer = trim(alternative.getAnswerText());
            if (answer.isEmpty()) {
                throw new BusinessException(
                        "متبادل جواب خالی نہیں ہو سکتا۔");
            }

            validatePersianText(answer, "متبادل جواب");
            String normalizedAnswer =
                    answer.toLowerCase(Locale.ROOT);

            if (!uniqueAnswers.add(normalizedAnswer)) {
                throw new BusinessException(
                        "ایک ہی متبادل جواب دوبارہ شامل نہیں کیا جا سکتا۔");
            }

            alternative.setAnswerText(answer);
        }
    }

    private boolean containsMissingPosition(String sentence) {
        return sentence.contains("____")
                || sentence.contains("[blank]")
                || sentence.contains("{blank}");
    }

    private void requireExistingChapter(int chapterId) {
        if (chapterId <= 0 || dal.findById(chapterId) == null) {
            throw new BusinessException("منتخب باب موجود نہیں ہے۔");
        }
    }

    private void requireQuestionInChapter(
            int chapterId,
            int questionId) {

        if (questionId <= 0) {
            throw new BusinessException("سوال کی شناخت درست نہیں ہے۔");
        }

        UC7SentenceCompletionQuestionDTO question =
                dal.findSentenceCompletionById(questionId);

        if (question == null || question.getChapterId() != chapterId) {
            throw new BusinessException(
                    "یہ سوال منتخب باب میں موجود نہیں ہے۔");
        }
    }
    
    private void requireSentenceCompletionEnabled(int chapterId) {
        if (dal.findExerciseConfiguration(chapterId) == null
                || !dal.findExerciseConfiguration(chapterId)
                        .hasExerciseType(ExerciseTypeEnum.SENTENCE_COMPLETION)) {
            throw new BusinessException(
                "Sentence Completion exercise is not enabled for this chapter."
            );
        }
    }
    
    @Override
    public boolean isSentenceCompletionEnabled(int chapterId) {
        requireExistingChapter(chapterId);

        if (dal.findExerciseConfiguration(chapterId) == null) {
            return false;
        }

        return dal.findExerciseConfiguration(chapterId)
                .hasExerciseType(ExerciseTypeEnum.SENTENCE_COMPLETION);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    } 
}
