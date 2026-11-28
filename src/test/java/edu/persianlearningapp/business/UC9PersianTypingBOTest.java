package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.DTO.UC9PersianTypingQuestionDTO;

class UC9PersianTypingBOTest {
    private static final int CHAPTER = 1;
    private static final int OTHER_CHAPTER = 2;
    private static final int DISABLED_CHAPTER = 3;
    private static final int QUESTION_ID = 17;

    private UC9DALStub dal;
    private IUC9PersianTypingBO bo;

    @BeforeEach
    void setUp() {
        dal = new UC9DALStub();
        bo = new UC9PersianTypingBO(dal);
    }

    @Test
    void addsQuestionWithoutAlternatives() {
        UC9PersianTypingQuestionDTO question = draft();

        assertEquals(QUESTION_ID, bo.addQuestion(question));

        assertSame(question, dal.writtenQuestion);
        assertEquals(CHAPTER, dal.writtenQuestion.getChapterId());
        assertTrue(dal.writtenQuestion.getAlternatives().isEmpty());
        assertEquals(1, dal.writeCalls);
    }

    @Test
    void preservesEnteredPersianTextAndAlternativeOrder() {
        UC9PersianTypingQuestionDTO question = draft();
        question.setPrompt("  نام این کتاب چیست؟\nشمارهٔ ۱۲  ");
        question.setModelAnswer("  کتابِ ۱۲، چاپ 3.  ");
        UC9AcceptedAlternativeDTO first = alternative("  کتاب شمارهٔ ۱۲  ");
        UC9AcceptedAlternativeDTO second = alternative("نسخهٔ ۳");
        question.setAlternatives(Arrays.asList(first, second));

        bo.addQuestion(question);

        assertEquals("  نام این کتاب چیست؟\nشمارهٔ ۱۲  ", dal.writtenQuestion.getPrompt());
        assertEquals("  کتابِ ۱۲، چاپ 3.  ", dal.writtenQuestion.getModelAnswer());
        assertEquals(Arrays.asList(first, second), dal.writtenQuestion.getAlternatives());
        assertEquals("  کتاب شمارهٔ ۱۲  ", first.getAnswerText());
        assertEquals("نسخهٔ ۳", second.getAnswerText());
    }

    @Test
    void listsInSavedOrderAndViewsOnlySelectedChapter() {
        UC9PersianTypingQuestionDTO first = new UC9PersianTypingQuestionDTO(
                24, CHAPTER, "نام چیست؟", "کتاب", 2);
        dal.listedQuestions = Arrays.asList(first, dal.savedQuestion);

        assertTrue(bo.isPersianTypingEnabled(CHAPTER));
        assertEquals(Arrays.asList(first, dal.savedQuestion), bo.listQuestions(CHAPTER));
        assertEquals(CHAPTER, dal.listedChapterId);
        assertSame(dal.savedQuestion, bo.getQuestion(CHAPTER, QUESTION_ID));
        assertThrows(BusinessException.class, () -> bo.getQuestion(OTHER_CHAPTER, QUESTION_ID));
        assertThrows(BusinessException.class, () -> bo.getQuestion(CHAPTER, 0));
        assertThrows(BusinessException.class, () -> bo.getQuestion(CHAPTER, 99));
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void rejectsInvalidOrMissingChapter() {
        assertThrows(BusinessException.class, () -> bo.addQuestion(question(0, 0)));
        assertEquals(0, dal.chapterLookups);
        assertThrows(BusinessException.class, () -> bo.addQuestion(question(0, 99)));
        assertThrows(BusinessException.class, () -> bo.listQuestions(99));
        assertEquals(0, dal.configurationLookups);
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void disabledChapterRejectsWritesAndKeepsStoredQuestion() {
        dal.savedQuestion = question(QUESTION_ID, DISABLED_CHAPTER);
        assertFalse(bo.isPersianTypingEnabled(DISABLED_CHAPTER));
        assertTrue(bo.listQuestions(DISABLED_CHAPTER).isEmpty());
        assertThrows(BusinessException.class, () -> bo.addQuestion(question(0, DISABLED_CHAPTER)));
        assertThrows(BusinessException.class, () -> bo.updateQuestion(question(QUESTION_ID, DISABLED_CHAPTER)));
        assertThrows(BusinessException.class, () -> bo.deleteQuestion(DISABLED_CHAPTER, QUESTION_ID, true));
        assertEquals(0, dal.listCalls);
        assertEquals(0, dal.writeCalls);
        assertEquals(QUESTION_ID, dal.savedQuestion.getQuestionId());
    }

    @Test
    void missingOrMismatchedConfigurationCannotEnableAuthoring() {
        dal.useConfigurationOverride = true;
        assertFalse(bo.isPersianTypingEnabled(CHAPTER));
        dal.configurationOverride = new ExerciseConfigurationDTO(OTHER_CHAPTER);
        dal.configurationOverride.addExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
        assertFalse(bo.isPersianTypingEnabled(CHAPTER));
        assertThrows(BusinessException.class, () -> bo.addQuestion(draft()));
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void rejectsNullQuestionAndUnicodeBlankPrompts() {
        assertThrows(BusinessException.class, () -> bo.addQuestion(null));
        assertThrows(BusinessException.class, () -> bo.updateQuestion(null));
        for (String text : new String[] {null, "", " \t", "\u2003\u00A0\n"}) {
            UC9PersianTypingQuestionDTO question = draft();
            question.setPrompt(text);
            assertThrows(BusinessException.class, () -> bo.addQuestion(question));
        }
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void rejectsModelAnswersThatNormalizeToEmpty() {
        for (String text : new String[] {null, "", "\u2002\t", "؟!ـ\u064E"}) {
            UC9PersianTypingQuestionDTO question = draft();
            question.setModelAnswer(text);
            assertThrows(BusinessException.class, () -> bo.addQuestion(question));
        }
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void rejectsExplicitBlankAlternativesAndNullEntries() {
        for (UC9AcceptedAlternativeDTO entry : Arrays.asList(
                null, alternative(null), alternative(""), alternative("\u2003 "), alternative("،؟ـ"))) {
            UC9PersianTypingQuestionDTO question = draft();
            question.setAlternatives(Arrays.asList(alternative("دفتر"), entry));
            BusinessException error = assertThrows(BusinessException.class, () -> bo.addQuestion(question));
            assertTrue(error.getMessage().contains("2"));
        }
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void rejectsModelDuplicateAcrossArabicFormsAndIgnorableCharacters() {
        UC9PersianTypingQuestionDTO question = draft();
        question.setModelAnswer("  كِتابـ،  علي  ");
        question.setAlternatives(Collections.singletonList(alternative("کتاب علی")));

        assertThrows(BusinessException.class, () -> bo.addQuestion(question));
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void rejectsDuplicateAlternativesAcrossCanonicalUnicodeForms() {
        UC9PersianTypingQuestionDTO question = draft();
        question.setAlternatives(Arrays.asList(alternative("آباد"), alternative("ا\u0653باد")));

        assertThrows(BusinessException.class, () -> bo.addQuestion(question));
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void updatesPromptModelAndRetainedAlternativesInSubmittedOrder() {
        UC9PersianTypingQuestionDTO edit = question(QUESTION_ID, CHAPTER);
        edit.setPrompt("در این تصویر چه می‌بینید؟");
        edit.setModelAnswer("  دفترِ من  ");
        UC9AcceptedAlternativeDTO kept = new UC9AcceptedAlternativeDTO(41, QUESTION_ID, "دفترچه", 1);
        UC9AcceptedAlternativeDTO added = alternative("دفتر من است");
        edit.setAlternatives(Arrays.asList(added, kept));

        bo.updateQuestion(edit);

        assertSame(edit, dal.writtenQuestion);
        assertEquals("در این تصویر چه می‌بینید؟", dal.writtenQuestion.getPrompt());
        assertEquals("  دفترِ من  ", dal.writtenQuestion.getModelAnswer());
        assertEquals(Arrays.asList(added, kept), dal.writtenQuestion.getAlternatives());
        assertEquals(41, kept.getAlternativeId());
        assertEquals(1, dal.writeCalls);
    }

    @Test
    void invalidEditLeavesStoredQuestionAndDraftUnchanged() {
        UC9PersianTypingQuestionDTO edit = question(QUESTION_ID, CHAPTER);
        edit.setPrompt("  متن جدید؟  ");
        edit.setModelAnswer("كِتاب");
        edit.setAlternatives(Collections.singletonList(alternative("کتاب")));

        assertThrows(BusinessException.class, () -> bo.updateQuestion(edit));

        assertEquals(0, dal.writeCalls);
        assertEquals("نام چیست؟", bo.getQuestion(CHAPTER, QUESTION_ID).getPrompt());
        assertEquals("  متن جدید؟  ", edit.getPrompt());
        assertEquals("كِتاب", edit.getModelAnswer());
    }

    @Test
    void rejectsAlternativeFromAnotherQuestionBeforeWriting() {
        UC9PersianTypingQuestionDTO edit = question(QUESTION_ID, CHAPTER);
        edit.setAlternatives(Collections.singletonList(new UC9AcceptedAlternativeDTO(41, 99, "دفتر", 1)));

        assertThrows(BusinessException.class, () -> bo.updateQuestion(edit));
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void rejectsMissingOrCrossChapterQuestionBeforeWriting() {
        assertThrows(BusinessException.class, () -> bo.updateQuestion(question(QUESTION_ID, OTHER_CHAPTER)));
        assertThrows(BusinessException.class, () -> bo.deleteQuestion(OTHER_CHAPTER, QUESTION_ID, true));
        assertThrows(BusinessException.class, () -> bo.updateQuestion(question(0, CHAPTER)));
        assertThrows(BusinessException.class, () -> bo.deleteQuestion(CHAPTER, 99, true));
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void cancelledDeletionDoesNotCallDAL() {
        bo.deleteQuestion(CHAPTER, QUESTION_ID, false);
        bo.deleteQuestion(-1, -1, false);

        assertEquals(0, dal.chapterLookups);
        assertEquals(0, dal.configurationLookups);
        assertEquals(0, dal.questionLookups);
        assertEquals(0, dal.writeCalls);
    }

    @Test
    void confirmedDeletionDelegatesTheChapterAndQuestion() {
        bo.deleteQuestion(CHAPTER, QUESTION_ID, true);

        assertEquals(1, dal.writeCalls);
        assertEquals(CHAPTER, dal.deletedChapterId);
        assertEquals(QUESTION_ID, dal.deletedQuestionId);
    }

    @Test
    void reportsFailedWriteResults() {
        dal.writesSucceed = false;

        assertThrows(BusinessException.class, () -> bo.addQuestion(draft()));
        assertThrows(BusinessException.class, () -> bo.updateQuestion(question(QUESTION_ID, CHAPTER)));
        assertThrows(BusinessException.class, () -> bo.deleteQuestion(CHAPTER, QUESTION_ID, true));
        assertEquals(3, dal.writeCalls);
        assertEquals("کتاب", dal.savedQuestion.getModelAnswer());
    }

    private static UC9PersianTypingQuestionDTO draft() {
        return question(0, CHAPTER);
    }

    private static UC9PersianTypingQuestionDTO question(int questionId, int chapterId) {
        return new UC9PersianTypingQuestionDTO(questionId, chapterId, "نام چیست؟", "کتاب", 4);
    }

    private static UC9AcceptedAlternativeDTO alternative(String answer) {
        return new UC9AcceptedAlternativeDTO(0, 0, answer, 0);
    }

    private static final class UC9DALStub extends StubDALFacade {
        private UC9PersianTypingQuestionDTO savedQuestion = question(QUESTION_ID, CHAPTER);
        private List<UC9PersianTypingQuestionDTO> listedQuestions = Collections.emptyList();
        private boolean useConfigurationOverride;
        private ExerciseConfigurationDTO configurationOverride;
        private boolean writesSucceed = true;
        private UC9PersianTypingQuestionDTO writtenQuestion;
        private int chapterLookups;
        private int configurationLookups;
        private int questionLookups;
        private int listCalls;
        private int writeCalls;
        private int listedChapterId;
        private int deletedChapterId;
        private int deletedQuestionId;

        @Override
        public UC1ChapterDTO findById(int chapterId) {
            chapterLookups++;
            return chapterId == CHAPTER || chapterId == OTHER_CHAPTER || chapterId == DISABLED_CHAPTER
                    ? new UC1ChapterDTO(chapterId, "باب") : null;
        }

        @Override
        public ExerciseConfigurationDTO findExerciseConfiguration(int chapterId) {
            configurationLookups++;
            if (useConfigurationOverride) {
                return configurationOverride;
            }
            ExerciseConfigurationDTO configuration = new ExerciseConfigurationDTO(chapterId);
            configuration.addExerciseType(ExerciseTypeEnum.TRANSLATION);
            if (chapterId != DISABLED_CHAPTER) {
                configuration.addExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
            }
            return configuration;
        }

        @Override
        public List<UC9PersianTypingQuestionDTO> findPersianTypingQuestionsByChapterId(int chapterId) {
            listCalls++;
            listedChapterId = chapterId;
            return listedQuestions;
        }

        @Override
        public UC9PersianTypingQuestionDTO findPersianTypingQuestionById(int chapterId, int questionId) {
            questionLookups++;
            return savedQuestion.getChapterId() == chapterId && savedQuestion.getQuestionId() == questionId
                    ? savedQuestion : null;
        }

        @Override
        public int insertPersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
            writeCalls++;
            writtenQuestion = question;
            return writesSucceed ? QUESTION_ID : 0;
        }

        @Override
        public boolean updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
            writeCalls++;
            writtenQuestion = question;
            return writesSucceed;
        }

        @Override
        public boolean deletePersianTypingQuestion(int chapterId, int questionId) {
            writeCalls++;
            deletedChapterId = chapterId;
            deletedQuestionId = questionId;
            return writesSucceed;
        }
    }
}
