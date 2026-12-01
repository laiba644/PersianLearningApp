package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC7UC8AcceptedAlternative;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

/**
 * CFG paths for UC8TranslationBO (normal returns and explicit validation failures).
 * The alternatives loop runs zero, once and repeatedly. After a valid answer it
 * can exit, accept another, reject a duplicate, or reject invalid text.
 * Update/delete paths cover lookup failure, chapter mismatch, DAL failure and
 * success. Cancelled deletion exits before lookup.
 */
public class UC8TranslationBOTest {
    private UC8FakeFacadeStub dal;
    private IUC8TranslationBO bo;

    @BeforeEach
    void setUp() {
        dal = new UC8FakeFacadeStub();
        dal.addChapter(1, "First");
        dal.addChapter(2, "Second");
        dal.enableTranslation(1);
        dal.findExerciseConfiguration(2).addExerciseType(ExerciseTypeEnum.SENTENCE_COMPLETION);
        bo = new UC8TranslationBO(dal);
    }

    private UC8TranslationQuestionDTO question(int id, int chapter) {
        return new UC8TranslationQuestionDTO(id, chapter, "کتاب خوب است", "کتاب اچھی ہے", 1);
    }

    private void assertAnswers(UC8TranslationQuestionDTO saved, String main, String... extras) {
        assertEquals(main, saved.getModelTranslation());
        assertEquals(extras.length, saved.getAlternatives().size());
        for (int index = 0; index < extras.length; index++) {
            assertEquals(extras[index], saved.getAlternatives().get(index).getAnswerText());
        }
    }

    @Test
    void preservesUnicodeMainAnswerAndAlternativeOrderOnAddAndEdit() {
        String source = "  می‌روم، سلام!  ";
        String main = "میں جاتا ہوں۔";
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setSourceText(source);
        q.setModelTranslation(main);
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "پہلا جواب", 1));
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "دوسرا جواب", 2));
        int id = bo.addQuestion(q);
        assertEquals(source, bo.getQuestion(id).getSourceText());
        assertAnswers(bo.getQuestion(id), main, "پہلا جواب", "دوسرا جواب");

        UC8TranslationQuestionDTO edit = question(id, 1);
        edit.setModelTranslation(main);
        edit.addAlternative(new UC7UC8AcceptedAlternative(0, id, "دوسرا جواب", 1));
        edit.addAlternative(new UC7UC8AcceptedAlternative(0, id, "پہلا جواب", 2));
        bo.updateQuestion(edit);
        assertEquals(edit.getSourceText(), bo.getQuestion(id).getSourceText());
        assertAnswers(bo.getQuestion(id), main, "دوسرا جواب", "پہلا جواب");
    }

    @Test
    void listsChapterQuestionsInDisplayOrder() {
        UC8TranslationQuestionDTO later = question(0, 1);
        later.setDisplayOrder(2);
        int laterId = bo.addQuestion(later);
        int firstId = bo.addQuestion(question(0, 1));
        dal.insertTranslation(question(0, 2));
        List<UC8TranslationQuestionDTO> result = bo.listQuestions(1);
        assertEquals(2, result.size());
        assertEquals(Arrays.asList(firstId, laterId),
                Arrays.asList(result.get(0).getQuestionId(), result.get(1).getQuestionId()));
        assertTrue(bo.listQuestions(2).isEmpty());
    }

    @Test
    void rejectsBlankSourceAndMissingMainTranslation() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setSourceText("   ");
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        q.setSourceText("سلام");
        q.setModelTranslation(null);
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        q.setModelTranslation("  ");
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
    }

    @Test
    void invalidEditAfterValidAlternativeKeepsPreviouslySavedValues() {
        UC8TranslationQuestionDTO original = question(0, 1);
        original.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "پرانا جواب", 1));
        int id = bo.addQuestion(original);
        UC8TranslationQuestionDTO edit = question(id, 1);
        edit.setSourceText("سلام");
        edit.setModelTranslation("نیا جواب");
        edit.addAlternative(new UC7UC8AcceptedAlternative(0, id, "متبادل", 1));
        edit.getAlternatives().add(null);
        assertThrows(IllegalArgumentException.class, () -> bo.updateQuestion(edit));
        assertEquals(0, dal.updateCalls);
        assertEquals("کتاب خوب است", bo.getQuestion(id).getSourceText());
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے", "پرانا جواب");
    }

    @Test
    void rejectsMissingFacade() {
        assertThrows(IllegalArgumentException.class, () -> new UC8TranslationBO(null));
    }
    @Test
    void rejectsDisabledAndMissingChapters() {
        assertFalse(bo.isTranslationEnabled(2));
        assertThrows(BusinessException.class, () -> bo.addQuestion(question(0, 99)));
        assertThrows(BusinessException.class, () -> bo.addQuestion(question(0, 2)));
        assertThrows(BusinessException.class, () -> bo.listQuestions(99));
        assertThrows(BusinessException.class, () -> bo.isTranslationEnabled(0));
        assertEquals(0, dal.insertCalls);
    }

    @Test
    void rejectsInvalidSourceModelAndAlternative() {
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(null));
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setSourceText("English");
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        q.setSourceText("کتاب");
        q.setModelTranslation("123");
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        q.setModelTranslation("کتاب");
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, " ", 1));
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
    }

    @Test
    void rejectsDuplicateAnswersAfterNormalization() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setModelTranslation("آب");
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, " ا\u0653ب ", 1));
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        q.setModelTranslation("پانی");
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "آب", 2));
        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
    }

    @Test
    void updatesExistingQuestion() {
        int id = bo.addQuestion(question(0, 1));
        UC8TranslationQuestionDTO updated = question(id, 1);
        updated.setModelTranslation("نیا جواب");
        bo.updateQuestion(updated);
        assertSame(updated, bo.getQuestion(id));
        assertEquals(1, dal.updateCalls);
    }

    @Test
    void rejectsMissingQuestionAndWrongChapter() {
        assertThrows(BusinessException.class, () -> bo.getQuestion(0));
        assertThrows(BusinessException.class, () -> bo.updateQuestion(question(99, 1)));
        int id = bo.addQuestion(question(0, 1));
        dal.enableTranslation(2);
        assertThrows(BusinessException.class, () -> bo.updateQuestion(question(id, 2)));
        assertThrows(BusinessException.class, () -> bo.deleteQuestion(2, id, true));
        assertEquals(0, dal.updateCalls);
        assertEquals(0, dal.deleteCalls);
    }

    @Test
    void deletesOnlyAfterConfirmation() {
        UC8TranslationQuestionDTO target = question(0, 1);
        target.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "متبادل", 1));
        int id = bo.addQuestion(target);
        UC8TranslationQuestionDTO other = question(0, 1);
        other.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "دوسرا", 1));
        int otherId = bo.addQuestion(other);
        bo.deleteQuestion(1, id, false);
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے", "متبادل");
        assertEquals(0, dal.deleteCalls);
        assertEquals(id, bo.getQuestion(id).getQuestionId());
        bo.deleteQuestion(1, id, true);
        assertEquals(1, dal.deleteCalls);
        assertAnswers(bo.getQuestion(otherId), "کتاب اچھی ہے", "دوسرا");
        assertThrows(BusinessException.class, () -> bo.getQuestion(id));
    }

    @Test
    void reportsFailedWritesAndKeepsOriginalQuestion() {
        UC8TranslationQuestionDTO original = question(0, 1);
        int id = bo.addQuestion(original);
        dal.forceUpdateFailure = true;
        dal.forceDeleteFailure = true;
        assertThrows(BusinessException.class, () -> bo.updateQuestion(question(id, 1)));
        assertThrows(BusinessException.class, () -> bo.deleteQuestion(1, id, true));
        assertSame(original, bo.getQuestion(id));
    }
    @Test
    void rejectsNullSource() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setSourceText(null);

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void rejectsEmptySource() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setSourceText("");

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void rejectsMixedScriptSource() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setSourceText("سلام hello");

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void rejectsPunctuationOnlyModel() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setModelTranslation("؟!");

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void rejectsLatinLettersInModel() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.setModelTranslation("اردو A");

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void rejectsAlternativeWithoutLetters() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "۱۲۳", 1));

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void rejectsNullAnswerText() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, null, 1));

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void rejectsAlternativeWithForeignScript() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "کتاب book", 1));

        assertThrows(IllegalArgumentException.class, () -> bo.addQuestion(q));
        assertEquals(0, dal.insertCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void preservesSourceWithDigitsAndPunctuation() {
        UC8TranslationQuestionDTO q = question(0, 1);
        String text = "کتاب ۱۲، صفحہ 3۔";
        q.setSourceText(text);

        int id = bo.addQuestion(q);
        assertEquals(text, bo.getQuestion(id).getSourceText());
    }

    @Test
    void preservesModelWithDiacritics() {
        UC8TranslationQuestionDTO q = question(0, 1);
        String text = "کِتاب اچھی ہے۔";
        q.setModelTranslation(text);

        int id = bo.addQuestion(q);
        assertEquals(text, bo.getQuestion(id).getModelTranslation());
    }

    @Test
    void preservesMultilineSource() {
        UC8TranslationQuestionDTO q = question(0, 1);
        String text = "سلام\nدنیا";
        q.setSourceText(text);

        int id = bo.addQuestion(q);
        assertEquals(text, bo.getQuestion(id).getSourceText());
    }

    @Test
    void acceptsQuestionWithoutExtraAnswers() {
        int id = bo.addQuestion(question(0, 1));
        UC8TranslationQuestionDTO saved = bo.getQuestion(id);

        assertEquals(1, saved.getChapterId());
        assertAnswers(saved, "کتاب اچھی ہے");
    }

    @Test
    void emptyEnabledChapterHasNoQuestions() {
        assertTrue(bo.isTranslationEnabled(1));
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void enabledChapterCanHaveMultipleExerciseTypes() {
        dal.enableTranslation(2);
        int id = bo.addQuestion(question(0, 2));

        assertEquals(id, bo.listQuestions(2).get(0).getQuestionId());
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void questionIdsIdentifyDistinctQuestions() {
        int first = bo.addQuestion(question(0, 1));
        int second = bo.addQuestion(question(0, 1));

        assertNotEquals(first, second);
        assertEquals(first, bo.getQuestion(first).getQuestionId());
        assertEquals(second, bo.getQuestion(second).getQuestionId());
    }

    @Test
    void editCanRemoveAllExtraAnswers() {
        UC8TranslationQuestionDTO original = question(0, 1);
        original.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "متبادل", 1));
        int id = bo.addQuestion(original);

        bo.updateQuestion(question(id, 1));
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے");
    }

    @Test
    void editingDisplayOrderChangesListPosition() {
        int first = bo.addQuestion(question(0, 1));
        UC8TranslationQuestionDTO later = question(0, 1);
        later.setDisplayOrder(2);
        int second = bo.addQuestion(later);
        UC8TranslationQuestionDTO edit = question(first, 1);
        edit.setDisplayOrder(3);

        bo.updateQuestion(edit);
        List<UC8TranslationQuestionDTO> ordered = bo.listQuestions(1);
        assertEquals(second, ordered.get(0).getQuestionId());
        assertEquals(first, ordered.get(1).getQuestionId());
    }

    @Test
    void blankSourceEditKeepsOriginal() {
        int id = bo.addQuestion(question(0, 1));
        UC8TranslationQuestionDTO edit = question(id, 1);
        edit.setSourceText(" ");

        assertThrows(IllegalArgumentException.class, () -> bo.updateQuestion(edit));
        assertEquals(0, dal.updateCalls);
        assertEquals("کتاب خوب است", bo.getQuestion(id).getSourceText());
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے");
    }

    @Test
    void missingModelEditKeepsOriginal() {
        int id = bo.addQuestion(question(0, 1));
        UC8TranslationQuestionDTO edit = question(id, 1);
        edit.setModelTranslation(null);

        assertThrows(IllegalArgumentException.class, () -> bo.updateQuestion(edit));
        assertEquals(0, dal.updateCalls);
        assertEquals("کتاب خوب است", bo.getQuestion(id).getSourceText());
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے");
    }

    @Test
    void repeatedModelAsAlternativeKeepsOriginal() {
        int id = bo.addQuestion(question(0, 1));
        UC8TranslationQuestionDTO edit = question(id, 1);
        edit.addAlternative(new UC7UC8AcceptedAlternative(0, id, edit.getModelTranslation(), 1));

        assertThrows(IllegalArgumentException.class, () -> bo.updateQuestion(edit));
        assertEquals(0, dal.updateCalls);
        assertEquals("کتاب خوب است", bo.getQuestion(id).getSourceText());
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے");
    }

    @Test
    void disabledChapterRejectsEditOfExistingQuestion() {
        int id = dal.insertTranslation(question(0, 2));
        UC8TranslationQuestionDTO edit = question(id, 2);
        edit.setModelTranslation("نیا جواب");

        assertThrows(BusinessException.class, () -> bo.updateQuestion(edit));
        assertEquals(0, dal.updateCalls);
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے");
    }

    @Test
    void editRejectsNullQuestion() {
        assertThrows(IllegalArgumentException.class, () -> bo.updateQuestion(null));
        assertEquals(0, dal.updateCalls);
    }

    @Test
    void cancelDoesNotRequireAnExistingQuestion() {
        bo.deleteQuestion(1, 99, false);
        assertEquals(0, dal.deleteCalls);
    }

    @Test
    void confirmedDeletionRejectsMissingQuestion() {
        assertThrows(BusinessException.class, () -> bo.deleteQuestion(1, 99, true));
        assertEquals(0, dal.deleteCalls);
    }

    @Test
    void deletingSameQuestionTwiceReportsMissingQuestion() {
        int id = bo.addQuestion(question(0, 1));
        bo.deleteQuestion(1, id, true);

        assertThrows(BusinessException.class, () -> bo.deleteQuestion(1, id, true));
        assertEquals(1, dal.deleteCalls);
        assertTrue(bo.listQuestions(1).isEmpty());
    }

    @Test
    void failedDeletionRetainsMainAndExtraAnswers() {
        UC8TranslationQuestionDTO q = question(0, 1);
        q.addAlternative(new UC7UC8AcceptedAlternative(0, 0, "متبادل", 1));
        int id = bo.addQuestion(q);
        dal.forceDeleteFailure = true;

        assertThrows(BusinessException.class, () -> bo.deleteQuestion(1, id, true));
        assertEquals(1, dal.deleteCalls);
        assertAnswers(bo.getQuestion(id), "کتاب اچھی ہے", "متبادل");
    }

    @Test
    void viewRejectsUnknownPositiveId() {
        int id = bo.addQuestion(question(0, 1));
        assertThrows(BusinessException.class, () -> bo.getQuestion(id + 1));
        assertEquals(id, bo.getQuestion(id).getQuestionId());
    }

}


