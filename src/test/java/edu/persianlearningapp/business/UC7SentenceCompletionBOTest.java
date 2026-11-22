
package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import edu.persianlearningapp.DTO.AcceptedAlternative;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.DTO.UC7SentenceCompletionQuestionDTO;

class UC7SentenceCompletionBOTest {

    private UC7FakeFacadeStub dal;
    private IUC7SentenceCompletionBO bo;

    @BeforeEach
    void setUp() {
        dal = new UC7FakeFacadeStub();
        bo = new UC7SentenceCompletionBO(dal);

        dal.addChapter(1, "Chapter One");
        dal.enableSentenceCompletion(1);
    }

    @Test
    void addQuestionSuccessfully() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1,
                        "She ____ to university every day.",
                        "goes",
                        0
                );

        int id = bo.addQuestion(question);

        assertEquals(1, id);
        assertEquals(1, dal.insertCalls);
        assertEquals(1, question.getQuestionId());
        assertEquals(
                "She ____ to university every day.",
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
                        0, 1, "   ", "goes", 0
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
                        0, 1, "She goes to university every day.",
                        "goes", 0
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
                        0, 1, "She ____ to university every day.",
                        "   ", 0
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
                    0, 1, "  She ____ home.  ", "  goes  ", 0
            );

    bo.addQuestion(question);

    assertEquals("She ____ home.", question.getIncompleteSentence());
    assertEquals("goes", question.getModelCompletion());
    assertEquals(1, dal.insertCalls);
}

    @Test
    void addQuestionRejectsBlankAlternative() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1, "She ____ home.", "goes", 0
                );

        question.addAlternative(
                new AcceptedAlternative(0, 0, "   ", 1)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsDuplicateAlternativesIgnoringCase() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1, "She ____ home.", "goes", 0
                );

        question.addAlternative(
                new AcceptedAlternative(0, 0, "Go", 1)
        );

        question.addAlternative(
                new AcceptedAlternative(0, 0, "go", 2)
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
                        0, 1, "She ____ home.", "goes", 0
                );

        question.setAlternatives(
                Arrays.asList((AcceptedAlternative) null)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionRejectsWhenExerciseIsDisabled() {

        dal.addChapter(2, "Disabled Chapter");

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 2, "She ____ home.", "goes", 0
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
                        0, 99, "She ____ home.", "goes", 0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void isSentenceCompletionEnabledReturnsCorrectStatus() {

        assertTrue(bo.isSentenceCompletionEnabled(1));

        dal.addChapter(2, "Disabled Chapter");

        assertFalse(bo.isSentenceCompletionEnabled(2));
    }


    @Test
    void updateQuestionSuccessfully() {

        UC7SentenceCompletionQuestionDTO existing =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(existing);

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "He ____ to school.", "goes", 1
                );

        bo.updateQuestion(updated);

        assertEquals(1, dal.updateCalls);
        assertSame(updated, dal.findSentenceCompletionById(10));
        assertEquals("He ____ to school.",
                dal.findSentenceCompletionById(10).getIncompleteSentence());
    }

    @Test
    void updateQuestionRejectsNonExistingQuestion() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        99, 1, "She ____ home.", "goes", 1
                );

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(question)
        );

        assertEquals(0, dal.updateCalls);
    }

    @Test
    void updateQuestionRejectsQuestionFromAnotherChapter() {

        dal.addChapter(2, "Chapter Two");
        dal.enableSentenceCompletion(2);

        UC7SentenceCompletionQuestionDTO existing =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(existing);

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        10, 2, "He ____ home.", "goes", 1
                );

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(updated)
        );

        assertEquals(0, dal.updateCalls);
    }

    @Test
    void updateQuestionRejectsWhenExerciseIsDisabled() {

        dal.addChapter(2, "Disabled Chapter");

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 2, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(question);

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(question)
        );

        assertEquals(0, dal.updateCalls);
    }

    @Test
    void deleteQuestionDoesNothingWhenNotConfirmed() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(question);

        bo.deleteQuestion(1, 10, false);

        assertEquals(0, dal.deleteCalls);
        assertNotNull(dal.findSentenceCompletionById(10));
    }

    @Test
    void deleteQuestionSuccessfullyWhenConfirmed() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(question);

        bo.deleteQuestion(1, 10, true);

        assertEquals(1, dal.deleteCalls);
        assertNull(dal.findSentenceCompletionById(10));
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
    void listQuestionsReturnsQuestionsOfChapter() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(question);

        assertEquals(1, bo.listQuestions(1).size());
        assertEquals(10, bo.listQuestions(1).get(0).getQuestionId());
    }

    @Test
    void getQuestionReturnsExistingQuestion() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(question);

        UC7SentenceCompletionQuestionDTO result =
                bo.getQuestion(10);

        assertNotNull(result);
        assertEquals(10, result.getQuestionId());
        assertEquals("goes", result.getModelCompletion());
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


    @Test
    void updateQuestionThrowsExceptionWhenDALUpdateFails() {

        UC7SentenceCompletionQuestionDTO existing =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(existing);
        dal.forceUpdateFailure = true;

        UC7SentenceCompletionQuestionDTO updated =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "He ____ home.", "goes", 1
                );

        assertThrows(
                BusinessException.class,
                () -> bo.updateQuestion(updated)
        );

        assertEquals(1, dal.updateCalls);
    }

    @Test
    void deleteQuestionThrowsExceptionWhenDALDeleteFails() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(question);
        dal.forceDeleteFailure = true;

        assertThrows(
                BusinessException.class,
                () -> bo.deleteQuestion(1, 10, true)
        );

        assertEquals(1, dal.deleteCalls);
        assertNotNull(dal.findSentenceCompletionById(10));
    }

    @Test
    void deleteQuestionRejectsWrongChapter() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        10, 1, "She ____ home.", "goes", 1
                );

        dal.addExistingQuestion(question);

        assertThrows(
                BusinessException.class,
                () -> bo.deleteQuestion(2, 10, true)
        );

        assertEquals(0, dal.deleteCalls);
    }

    @Test
    void listQuestionsRejectsWhenExerciseIsDisabled() {

        dal.addChapter(2, "Disabled Chapter");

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

    @Test
    void isSentenceCompletionEnabledRejectsNonExistingChapter() {

        assertThrows(
                BusinessException.class,
                () -> bo.isSentenceCompletionEnabled(99)
        );
    }


    @Test
    void addQuestionRejectsInvalidBlankMarker() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1, "She __ home.", "goes", 0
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
                        0, 1, "She ____ home.", null, 0
                );

        assertThrows(
                BusinessException.class,
                () -> bo.addQuestion(question)
        );

        assertEquals(0, dal.insertCalls);
    }

    @Test
    void addQuestionTrimsAlternativeAnswers() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1, "She ____ home.", "goes", 0
                );

        question.addAlternative(
                new AcceptedAlternative(0, 0, "  walks  ", 1)
        );

        bo.addQuestion(question);

        assertEquals(
                "walks",
                question.getAlternatives().get(0).getAnswerText()
        );

        assertEquals(1, dal.insertCalls);
    }

    @Test
    void addQuestionAcceptsSquareBracketBlankMarker() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1, "She [blank] home.", "goes", 0
                );

        int id = bo.addQuestion(question);

        assertTrue(id > 0);
        assertEquals(1, dal.insertCalls);
    }

    @Test
    void addQuestionAcceptsCurlyBraceBlankMarker() {

        UC7SentenceCompletionQuestionDTO question =
                new UC7SentenceCompletionQuestionDTO(
                        0, 1, "She {blank} home.", "goes", 0
                );

        int id = bo.addQuestion(question);

        assertTrue(id > 0);
        assertEquals(1, dal.insertCalls);
    }
    @Test
    void updateQuestionPreservesUpdatedDataAndAlternatives() {
        UC7SentenceCompletionQuestionDTO original =
            new UC7SentenceCompletionQuestionDTO(
                0, 1, "She ____ home.", "goes", 0
            );

        int questionId = bo.addQuestion(original);

        UC7SentenceCompletionQuestionDTO updated =
            new UC7SentenceCompletionQuestionDTO(
                questionId, 1, "He ____ to school.", "walks", 1
            );

        updated.addAlternative(
            new AcceptedAlternative(0, 0, "goes", 1)
        );
        updated.addAlternative(
            new AcceptedAlternative(0, 0, "travels", 2)
        );

        bo.updateQuestion(updated);

        UC7SentenceCompletionQuestionDTO saved =
            bo.getQuestion(questionId);

        assertEquals(questionId, saved.getQuestionId());
        assertEquals(1, saved.getChapterId());
        assertEquals("He ____ to school.", saved.getIncompleteSentence());
        assertEquals("walks", saved.getModelCompletion());

        assertEquals(2, saved.getAlternatives().size());
        assertEquals("goes", saved.getAlternatives().get(0).getAnswerText());
        assertEquals("travels", saved.getAlternatives().get(1).getAnswerText());
    }

    @Test
    void failedUpdateDoesNotChangeOriginalQuestionData() {
        UC7SentenceCompletionQuestionDTO original =
            new UC7SentenceCompletionQuestionDTO(
                0, 1, "She ____ home.", "goes", 0
            );

        int questionId = bo.addQuestion(original);

        UC7SentenceCompletionQuestionDTO updated =
            new UC7SentenceCompletionQuestionDTO(
                questionId, 1, "He ____ to school.", "walks", 1
            );

        dal.forceUpdateFailure = true;

        assertThrows(
            BusinessException.class,
            () -> bo.updateQuestion(updated)
        );

        UC7SentenceCompletionQuestionDTO saved =
            bo.getQuestion(questionId);

        assertEquals("She ____ home.", saved.getIncompleteSentence());
        assertEquals("goes", saved.getModelCompletion());
    }

    @Test
    void addQuestionRejectsMissingExerciseConfiguration() {
        dal.removeExerciseConfiguration(1);

        UC7SentenceCompletionQuestionDTO question =
            new UC7SentenceCompletionQuestionDTO(
                0, 1, "She ____ home.", "goes", 0
            );

        assertThrows(BusinessException.class, () -> bo.addQuestion(question));
        assertEquals(0, dal.insertCalls);
    }

    @Test
    void isSentenceCompletionEnabledReturnsFalseWhenConfigurationMissing() {
        dal.removeExerciseConfiguration(1);

        assertFalse(bo.isSentenceCompletionEnabled(1));
    }


}
