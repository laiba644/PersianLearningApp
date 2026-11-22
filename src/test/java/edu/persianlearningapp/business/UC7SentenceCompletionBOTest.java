
package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.DTO.UC7SentenceCompletionQuestionDTO;

class UC7SentenceCompletionBOTest {

    private UC7FakeFacadeStub dal;
    private IUC7SentenceCompletionBO bo;

    @BeforeEach
    void setUp() {
        dal = new UC7FakeFacadeStub();
        bo = new UC7SentenceCompletionBO(dal);

        dal.addChapter(1, "پہلا باب");
        dal.enableSentenceCompletion(1);
    }

    // =========================
    // ADD QUESTION TESTS
    // =========================

    @Test
    void addQuestionSuccessfully() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں ہر روز یونیورسٹی ____ جاتا ہوں۔",
                        "پیدل",
                        0
                );

        int id = bo.addQuestion(question);

        assertEquals(1, id);
        assertEquals(1, dal.insertCalls);
        assertEquals(1, question.getQuestionId());

        assertEquals(
                "میں ہر روز یونیورسٹی ____ جاتا ہوں۔",
                question.getIncompleteSentence()
        );
    }

    @Test
    void addQuestionRejectsNullQuestion() {

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(null)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsEmptySentence() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1, "   ", "جاتا ہوں", 0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsSentenceWithoutBlankMarker() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں ہر روز یونیورسٹی جاتا ہوں۔",
                        "جاتا ہوں",
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsEmptyModelCompletion() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں ہر روز یونیورسٹی ____ جاتا ہوں۔",
                        "   ",
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsNullModelCompletion() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں ہر روز یونیورسٹی ____ جاتا ہوں۔",
                        null,
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsEnglishText() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "I go to university ____ every day.",
                        "regularly",
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionTrimsSentenceAndModelCompletion() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "  میں ہر روز گھر ____ آتا ہوں۔  ",
                        "  پیدل  ",
                        0
                );

        bo.addQuestion(question);

        assertEquals(
                "میں ہر روز گھر ____ آتا ہوں۔",
                question.getIncompleteSentence()
        );

        assertEquals(
                "پیدل",
                question.getModelCompletion()
        );

        assertEquals(1, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsBlankAlternative() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں ہر روز گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        question.addAlternative(
                new UC7UC8AcceptedAlternative(0, 0, "   ", 1)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsDuplicateAlternatives() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        question.addAlternative(
                new UC7UC8AcceptedAlternative(0, 0, "پیدل", 1)
        );

        question.addAlternative(
                new UC7UC8AcceptedAlternative(0, 0, "پیدل", 2)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsNullAlternative() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        question.setAlternatives(
                Arrays.asList((UC7UC8AcceptedAlternative) null)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsWhenExerciseIsDisabled() {

        dal.addChapter(2, "دوسرا باب");

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 2,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsWhenChapterDoesNotExist() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 99,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionAcceptsUrduAlternative() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        question.addAlternative(
                new UC7UC8AcceptedAlternative(0, 0, "چل کر", 1)
        );

        int id = bo.addQuestion(question);

        assertTrue(id > 0);
        assertEquals(1, dal.insertCalls);
    }

    @Test
    void addQuestionTrimsAlternativeAnswers() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        question.addAlternative(
                new UC7UC8AcceptedAlternative(0, 0, "  چل کر  ", 1)
        );

        bo.addQuestion(question);

        assertEquals(
                "چل کر",
                question.getAlternatives().get(0).getAnswerText()
        );

        assertEquals(1, dal.insertCalls);
    }

    @Test
    void addQuestionAcceptsSquareBracketBlankMarker() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں [blank] گھر جاتا ہوں۔",
                        "روزانہ",
                        0
                );

        int id = bo.addQuestion(question);

        assertTrue(id > 0);
        assertEquals(1, dal.insertCalls);
    }

    @Test
    void addQuestionAcceptsCurlyBraceBlankMarker() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں {blank} گھر جاتا ہوں۔",
                        "روزانہ",
                        0
                );

        int id = bo.addQuestion(question);

        assertTrue(id > 0);
        assertEquals(1, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsInvalidBlankMarker() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں __ گھر جاتا ہوں۔",
                        "روزانہ",
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsMissingExerciseConfiguration() {

        dal.removeExerciseConfiguration(1);

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    // =========================
    // EXERCISE CONFIGURATION TESTS
    // =========================

    @Test
    void isSentenceCompletionEnabledReturnsCorrectStatus() {

        assertTrue(bo.isSentenceCompletionEnabled(1));

        dal.addChapter(2, "دوسرا باب");

        assertFalse(bo.isSentenceCompletionEnabled(2));
    }

    @Test
    void isSentenceCompletionEnabledRejectsNonExistingChapter() {

        assertThrows(
                BusinessException.class,
                () -> bo.isSentenceCompletionEnabled(99)
        );
    }

    @Test
    void isSentenceCompletionEnabledReturnsFalseWhenConfigurationMissing() {

        dal.removeExerciseConfiguration(1);

        assertFalse(bo.isSentenceCompletionEnabled(1));
    }

    // =========================
    // UPDATE QUESTION TESTS
    // =========================

    @Test
    void updateQuestionSuccessfully() {

        UC7SentenceCompletionQuestionDTO existing =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(existing);

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "وہ اسکول ____ جاتا ہے۔",
                        "روزانہ",
                        1
                );

        bo.updateQuestion(updated);

        assertEquals(1, dal.updateCalls);

        assertSame(
                updated,
                dal.findSentenceCompletionById(10)
        );

        assertEquals(
                "وہ اسکول ____ جاتا ہے۔",
                dal.findSentenceCompletionById(10)
                        .getIncompleteSentence()
        );
    }

    @Test
    void updateQuestionRejectsNonExistingQuestion() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        99, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(question)
        );

        assertEquals(0, dal.updateCalls);
    }

    @Test
    void updateQuestionRejectsQuestionFromAnotherChapter() {

        dal.addChapter(2, "دوسرا باب");
        dal.enableSentenceCompletion(2);

        UC7SentenceCompletionQuestionDTO existing =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(existing);

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        10, 2,
                        "وہ گھر ____ جاتا ہے۔",
                        "روزانہ",
                        1
                );

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(updated)
        );

        assertEquals(0, dal.updateCalls);
    }

    @Test
    void updateQuestionRejectsWhenExerciseIsDisabled() {

        dal.addChapter(2, "دوسرا باب");

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 2,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(question);

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(question)
        );

        assertEquals(0, dal.updateCalls);
    }

    @Test
    void updateQuestionThrowsExceptionWhenDALUpdateFails() {

        UC7SentenceCompletionQuestionDTO existing =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(existing);
        dal.forceUpdateFailure = true;

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "وہ اسکول ____ جاتا ہے۔",
                        "روزانہ",
                        1
                );

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(updated)
        );

        assertEquals(1, dal.updateCalls);
    }

    @Test
    void updateQuestionPreservesUpdatedDataAndAlternatives() {

        UC7SentenceCompletionQuestionDTO original =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        int questionId = bo.addQuestion(original);

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        questionId, 1,
                        "وہ اسکول ____ جاتا ہے۔",
                        "روزانہ",
                        1
                );

        updated.addAlternative(
                new UC7UC8AcceptedAlternative(0, 0, "ہمیشہ", 1)
        );

        updated.addAlternative(
                new UC7UC8AcceptedAlternative(0, 0, "اکثر", 2)
        );

        bo.updateQuestion(updated);

        UC7SentenceCompletionQuestionDTO saved =
                bo.getQuestion(questionId);

        assertEquals(questionId, saved.getQuestionId());
        assertEquals(1, saved.getChapterId());

        assertEquals(
                "وہ اسکول ____ جاتا ہے۔",
                saved.getIncompleteSentence()
        );

        assertEquals(
                "روزانہ",
                saved.getModelCompletion()
        );

        assertEquals(2, saved.getAlternatives().size());

        assertEquals(
                "ہمیشہ",
                saved.getAlternatives().get(0).getAnswerText()
        );

        assertEquals(
                "اکثر",
                saved.getAlternatives().get(1).getAnswerText()
        );
    }

    @Test
    void failedUpdateDoesNotChangeOriginalQuestionData() {

        UC7SentenceCompletionQuestionDTO original =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        0
                );

        int questionId = bo.addQuestion(original);

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        questionId, 1,
                        "وہ اسکول ____ جاتا ہے۔",
                        "روزانہ",
                        1
                );

        dal.forceUpdateFailure = true;

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(updated)
        );

        UC7SentenceCompletionQuestionDTO saved =
                bo.getQuestion(questionId);

        assertEquals(
                "میں گھر ____ آتا ہوں۔",
                saved.getIncompleteSentence()
        );

        assertEquals(
                "پیدل",
                saved.getModelCompletion()
        );
    }

    // =========================
    // DELETE QUESTION TESTS
    // =========================

    @Test
    void deleteQuestionDoesNothingWhenNotConfirmed() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(question);

        bo.deleteQuestion(1, 10, false);

        assertEquals(0, dal.deleteCalls);

        assertNotNull(
                dal.findSentenceCompletionById(10)
        );
    }

    @Test
    void deleteQuestionSuccessfullyWhenConfirmed() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(question);

        bo.deleteQuestion(1, 10, true);

        assertEquals(1, dal.deleteCalls);

        assertNull(
                dal.findSentenceCompletionById(10)
        );
    }

    @Test
    void deleteQuestionRejectsNonExistingQuestion() {

        assertThrows(
                BusinessException.class,
                () -> bo.deleteQuestion(1, 99, true)
        );

        assertEquals(0, dal.deleteCalls);
    }

    @Test
    void deleteQuestionThrowsExceptionWhenDALDeleteFails() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(question);
        dal.forceDeleteFailure = true;

        assertThrows(
                BusinessException.class,
                () -> bo.deleteQuestion(1, 10, true)
        );

        assertEquals(1, dal.deleteCalls);

        assertNotNull(
                dal.findSentenceCompletionById(10)
        );
    }

    @Test
    void deleteQuestionRejectsWrongChapter() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(question);

        assertThrows(
                BusinessException.class,
                () -> bo.deleteQuestion(2, 10, true)
        );

        assertEquals(0, dal.deleteCalls);
    }

    // =========================
    // LIST QUESTION TESTS
    // =========================

    @Test
    void listQuestionsReturnsQuestionsOfChapter() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(question);

        assertEquals(1, bo.listQuestions(1).size());

        assertEquals(
                10,
                bo.listQuestions(1).get(0).getQuestionId()
        );
    }

    @Test
    void listQuestionsRejectsWhenExerciseIsDisabled() {

        dal.addChapter(2, "دوسرا باب");

        assertThrows(
                BusinessException.class,
                () -> bo.listQuestions(2)
        );
    }

    @Test
    void listQuestionsRejectsNonExistingChapter() {

        assertThrows(
                BusinessException.class,
                () -> bo.listQuestions(99)
        );
    }

    // =========================
    // GET QUESTION TESTS
    // =========================

    @Test
    void getQuestionReturnsExistingQuestion() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1,
                        "میں گھر ____ آتا ہوں۔",
                        "پیدل",
                        1
                );

        dal.addExistingQuestion(question);

        UC7SentenceCompletionQuestionDTO result =
                bo.getQuestion(10);

        assertNotNull(result);
        assertEquals(10, result.getQuestionId());

        assertEquals(
                "پیدل",
                result.getModelCompletion()
        );
    }

    @Test
    void getQuestionRejectsInvalidQuestionId() {

        assertThrows(
                BusinessException.class,
                () -> bo.getQuestion(0)
        );
    }

    @Test
    void getQuestionRejectsNonExistingQuestion() {

        assertThrows(
                BusinessException.class,
                () -> bo.getQuestion(999)
        );
    }
}
