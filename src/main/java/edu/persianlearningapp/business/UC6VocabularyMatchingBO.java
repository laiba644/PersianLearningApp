package edu.persianlearningapp.business;

import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

import java.util.ArrayList;
import java.util.List;

public class UC6VocabularyMatchingBO implements IUC6VocabularyMatchingBO {
    private final IDALFacade dal;

    static final int MIN_PAIRS = 2;

    static final String MSG_CHAPTER_INVALID =
            "باب کی شناخت صفر سے بڑی ہونی چاہیے۔";
    static final String MSG_CHAPTER_NOT_FOUND =
            "منتخب باب موجود نہیں ہے۔";
    static final String MSG_QUESTION_NOT_FOUND =
            "یہ سوال اس باب میں موجود نہیں ہے۔";
    static final String MSG_PROMPT_BLANK =
            "ہدایت (سوال کا متن) خالی نہیں ہو سکتی۔";
    static final String MSG_TOO_FEW_PAIRS =
            "کم از کم دو مکمل جوڑے درکار ہیں۔";
    static final String MSG_DUPLICATE_PAIR =
            "ایک ہی جوڑا دو بار شامل نہیں ہو سکتا۔";
    static final String MSG_CONFLICTING_PAIR =
            "ایک ہی لفظ کے دو مختلف جوڑے نہیں ہو سکتے، اس سے ملاپ مبہم ہو جاتا ہے۔";

    static String incompletePairMessage(int pairNumber) {
        return "جوڑا نمبر " + pairNumber
                + " نامکمل ہے۔ دونوں طرف لفظ لکھیں۔";
    }

    public UC6VocabularyMatchingBO(IDALFacade dal) {
        this.dal = dal;
    }

    public List<UC6VocabularyMatchingQuestionDTO> listQuestions(int chapterId) {
        requireExistingChapter(chapterId);
        return dal.findVocabularyMatchingByChapterId(chapterId);
    }

    public UC6VocabularyMatchingQuestionDTO getQuestion(int chapterId, int questionId) {
        requireExistingChapter(chapterId);
        return requireExistingQuestion(chapterId, questionId);
    }

    public int addQuestion(int chapterId, String prompt,
            List<UC6MatchingPairDTO> pairs) {
        requireExistingChapter(chapterId);
        String cleanPrompt = validatePrompt(prompt);
        List<UC6MatchingPairDTO> cleanPairs = validateAndCleanPairs(pairs);

        UC6VocabularyMatchingQuestionDTO question =
                new UC6VocabularyMatchingQuestionDTO(0, chapterId, cleanPrompt, 0);
        question.setPairs(cleanPairs);
        return dal.insertVocabularyMatching(question);
    }

    public void editQuestion(int chapterId, int questionId, String prompt,
            List<UC6MatchingPairDTO> pairs) {
        requireExistingChapter(chapterId);
        String cleanPrompt = validatePrompt(prompt);
        List<UC6MatchingPairDTO> cleanPairs = validateAndCleanPairs(pairs);
        UC6VocabularyMatchingQuestionDTO existing =
                requireExistingQuestion(chapterId, questionId);

        UC6VocabularyMatchingQuestionDTO updated =
                new UC6VocabularyMatchingQuestionDTO(questionId, chapterId,
                        cleanPrompt, existing.getDisplayOrder());
        updated.setPairs(cleanPairs);
        if (!dal.updateVocabularyMatching(updated)) {
            throw new BusinessException(MSG_QUESTION_NOT_FOUND);
        }
    }

    public void deleteQuestion(int chapterId, int questionId, boolean confirmed) {
        if (!confirmed) {
            return;
        }
        requireExistingChapter(chapterId);
        requireExistingQuestion(chapterId, questionId);
        if (!dal.deleteVocabularyMatching(chapterId, questionId)) {
            throw new BusinessException(MSG_QUESTION_NOT_FOUND);
        }
    }

    private void requireExistingChapter(int chapterId) {
        if (chapterId <= 0) {
            throw new BusinessException(MSG_CHAPTER_INVALID);
        }
        if (dal.findById(chapterId) == null) {
            throw new BusinessException(MSG_CHAPTER_NOT_FOUND);
        }
    }

    private UC6VocabularyMatchingQuestionDTO requireExistingQuestion(
            int chapterId, int questionId) {
        UC6VocabularyMatchingQuestionDTO question =
                dal.findVocabularyMatchingById(chapterId, questionId);
        if (question == null) {
            throw new BusinessException(MSG_QUESTION_NOT_FOUND);
        }
        return question;
    }

    private static String validatePrompt(String prompt) {
        String clean = (prompt == null) ? "" : prompt.trim();
        if (clean.isEmpty()) {
            throw new BusinessException(MSG_PROMPT_BLANK);
        }
        return clean;
    }

    private static List<UC6MatchingPairDTO> validateAndCleanPairs(
            List<UC6MatchingPairDTO> pairs) {
        if (pairs == null || pairs.size() < MIN_PAIRS) {
            throw new BusinessException(MSG_TOO_FEW_PAIRS);
        }

        List<UC6MatchingPairDTO> cleaned = new ArrayList<UC6MatchingPairDTO>();
        for (int i = 0; i < pairs.size(); i++) {
            UC6MatchingPairDTO pair = pairs.get(i);
            String left = (pair == null || pair.getLeftText() == null)
                    ? "" : pair.getLeftText().trim();
            String right = (pair == null || pair.getRightText() == null)
                    ? "" : pair.getRightText().trim();
            if (left.isEmpty() || right.isEmpty()) {
                throw new BusinessException(incompletePairMessage(i + 1));
            }
            cleaned.add(new UC6MatchingPairDTO(0, left, right, i + 1));
        }

        for (int i = 0; i < cleaned.size(); i++) {
            for (int j = 0; j < i; j++) {
                UC6MatchingPairDTO earlier = cleaned.get(j);
                UC6MatchingPairDTO later = cleaned.get(i);
                boolean sameLeft = earlier.getLeftText().equals(later.getLeftText());
                boolean sameRight = earlier.getRightText().equals(later.getRightText());
                if (sameLeft && sameRight) {
                    throw new BusinessException(MSG_DUPLICATE_PAIR);
                }
                if (sameLeft || sameRight) {
                    throw new BusinessException(MSG_CONFLICTING_PAIR);
                }
            }
        }
        return cleaned;
    }
}