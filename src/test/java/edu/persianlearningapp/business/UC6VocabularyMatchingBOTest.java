package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;

public class UC6VocabularyMatchingBOTest {

    /** In-memory stand-in for the database: chapter 1 exists, chapter 2 does not. */
    private static class FakeDal extends StubDALFacade {
        final List<UC6VocabularyMatchingQuestionDTO> stored =
                new ArrayList<UC6VocabularyMatchingQuestionDTO>();
        int insertCalls;
        int updateCalls;
        int deleteCalls;
        UC6VocabularyMatchingQuestionDTO lastInserted;
        UC6VocabularyMatchingQuestionDTO lastUpdated;
        boolean updateResult = true;
        int nextId = 100;

        @Override
        public UC1ChapterDTO findById(int chapterId) {
            return (chapterId == 1) ? new UC1ChapterDTO(1, "Test Chapter") : null;
        }

        @Override
        public List<UC6VocabularyMatchingQuestionDTO> findVocabularyMatchingByChapterId(
                int chapterId) {
            List<UC6VocabularyMatchingQuestionDTO> result =
                    new ArrayList<UC6VocabularyMatchingQuestionDTO>();
            for (UC6VocabularyMatchingQuestionDTO q : stored) {
                if (q.getChapterId() == chapterId) {
                    result.add(q);
                }
            }
            return result;
        }

        @Override
        public UC6VocabularyMatchingQuestionDTO findVocabularyMatchingById(
                int chapterId, int questionId) {
            for (UC6VocabularyMatchingQuestionDTO q : stored) {
                if (q.getChapterId() == chapterId && q.getQuestionId() == questionId) {
                    return q;
                }
            }
            return null;
        }

        @Override
        public int insertVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
            insertCalls++;
            lastInserted = question;
            int id = nextId++;
            question.setQuestionId(id);
            stored.add(question);
            return id;
        }

        @Override
        public boolean updateVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
            updateCalls++;
            lastUpdated = question;
            return updateResult;
        }

        @Override
        public boolean deleteVocabularyMatching(int chapterId, int questionId) {
            deleteCalls++;
            UC6VocabularyMatchingQuestionDTO found =
                    findVocabularyMatchingById(chapterId, questionId);
            if (found == null) {
                return false;
            }
            stored.remove(found);
            return true;
        }
    }

    // ---------- helpers ----------

    private static UC6MatchingPairDTO pair(String left, String right) {
        return new UC6MatchingPairDTO(0, left, right, 0);
    }

    private static List<UC6MatchingPairDTO> twoGoodPairs() {
        return Arrays.asList(pair("کتاب", "کتاب"), pair("قلم", "قلم"));
    }

    private static UC6VocabularyMatchingQuestionDTO seedQuestion(
            FakeDal dal, int questionId, int displayOrder) {
        UC6VocabularyMatchingQuestionDTO q = new UC6VocabularyMatchingQuestionDTO(
                questionId, 1, "ملائیں", displayOrder);
        q.setPairs(Arrays.asList(
                new UC6MatchingPairDTO(1, "الف", "الف", 1),
                new UC6MatchingPairDTO(2, "ب", "ب", 2)));
        dal.stored.add(q);
        return q;
    }

    // ---------- create: success ----------

    @Test
    public void addQuestion_valid_returnsGeneratedIdAndSaves() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        int id = bo.addQuestion(1, "ملائیں", twoGoodPairs());

        assertEquals(100, id, "addQuestion must return the id given by the DAO.");
        assertEquals(1, dal.insertCalls);
        assertEquals(1, dal.lastInserted.getChapterId());
        assertEquals(2, dal.lastInserted.getPairs().size());
    }

    @Test
    public void addQuestion_trimsPromptAndPairText() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        bo.addQuestion(1, "  ملائیں  ",
                Arrays.asList(pair("  کتاب ", " کتاب  "), pair(" قلم", "قلم ")));

        assertEquals("ملائیں", dal.lastInserted.getPrompt());
        assertEquals("کتاب", dal.lastInserted.getPairs().get(0).getLeftText());
        assertEquals("کتاب", dal.lastInserted.getPairs().get(0).getRightText());
    }

    @Test
    public void addQuestion_assignsPairOrderFromListPosition() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        bo.addQuestion(1, "ملائیں", Arrays.asList(
                pair("الف", "الف"), pair("ب", "ب"), pair("پ", "پ")));

        List<UC6MatchingPairDTO> saved = dal.lastInserted.getPairs();
        assertEquals(3, saved.size());
        assertEquals(1, saved.get(0).getDisplayOrder());
        assertEquals(2, saved.get(1).getDisplayOrder());
        assertEquals(3, saved.get(2).getDisplayOrder());
        assertEquals("الف", saved.get(0).getLeftText());
        assertEquals("پ", saved.get(2).getLeftText());
    }

    @Test
    public void addQuestion_keepsPersianAndUrduCharactersUnchanged() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);
        String persian = "گُلِ سرخ";
        String urdu = "سرخ پھول";

        bo.addQuestion(1, "ملائیں", Arrays.asList(
                pair(persian, urdu), pair("چای", "چائے")));

        assertEquals(persian, dal.lastInserted.getPairs().get(0).getLeftText());
        assertEquals(urdu, dal.lastInserted.getPairs().get(0).getRightText());
    }

    @Test
    public void addQuestion_doesNotChangeTheCallersPairObjects() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);
        UC6MatchingPairDTO original = pair("  کتاب  ", "  کتاب  ");

        bo.addQuestion(1, "ملائیں", Arrays.asList(original, pair("قلم", "قلم")));

        assertEquals("  کتاب  ", original.getLeftText(),
                "Entered data must stay as the admin typed it.");
    }

    // ---------- create: prompt rules ----------

    @Test
    public void addQuestion_blankPrompt_throwsAndSavesNothing() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "   ", twoGoodPairs()));

        assertEquals(UC6VocabularyMatchingBO.MSG_PROMPT_BLANK, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_nullPrompt_throws() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, null, twoGoodPairs()));

        assertEquals(UC6VocabularyMatchingBO.MSG_PROMPT_BLANK, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    // ---------- create: pair count rules ----------

    @Test
    public void addQuestion_onlyOnePair_throwsAndSavesNothing() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں",
                        Arrays.asList(pair("کتاب", "کتاب"))));

        assertEquals(UC6VocabularyMatchingBO.MSG_TOO_FEW_PAIRS, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_noPairs_throws() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں", new ArrayList<UC6MatchingPairDTO>()));

        assertEquals(UC6VocabularyMatchingBO.MSG_TOO_FEW_PAIRS, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_nullPairList_throws() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں", null));

        assertEquals(UC6VocabularyMatchingBO.MSG_TOO_FEW_PAIRS, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    // ---------- create: incomplete pairs ----------

    @Test
    public void addQuestion_blankLeftSide_namesTheIncompletePair() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں",
                        Arrays.asList(pair("کتاب", "کتاب"), pair("   ", "قلم"))));

        assertEquals(UC6VocabularyMatchingBO.incompletePairMessage(2), ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_blankRightSide_namesTheIncompletePair() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں",
                        Arrays.asList(pair("کتاب", ""), pair("قلم", "قلم"))));

        assertEquals(UC6VocabularyMatchingBO.incompletePairMessage(1), ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    // ---------- create: duplicate and conflicting pairs ----------

    @Test
    public void addQuestion_duplicatePair_throwsAndSavesNothing() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں", Arrays.asList(
                        pair("کتاب", "کتاب"), pair("قلم", "قلم"), pair("کتاب", "کتاب"))));

        assertEquals(UC6VocabularyMatchingBO.MSG_DUPLICATE_PAIR, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_sameLeftDifferentRight_isConflict() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں",
                        Arrays.asList(pair("کتاب", "کتاب"), pair("کتاب", "قلم"))));

        assertEquals(UC6VocabularyMatchingBO.MSG_CONFLICTING_PAIR, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_sameRightDifferentLeft_isConflict() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں",
                        Arrays.asList(pair("کتاب", "کتاب"), pair("نامہ", "کتاب"))));

        assertEquals(UC6VocabularyMatchingBO.MSG_CONFLICTING_PAIR, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_duplicateAfterTrimming_isStillDuplicate() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(1, "ملائیں",
                        Arrays.asList(pair("کتاب", "کتاب"), pair("  کتاب ", " کتاب "))));

        assertEquals(UC6VocabularyMatchingBO.MSG_DUPLICATE_PAIR, ex.getMessage());
    }

    // ---------- chapter rules ----------

    @Test
    public void addQuestion_missingChapter_throwsAndSavesNothing() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(2, "ملائیں", twoGoodPairs()));

        assertEquals(UC6VocabularyMatchingBO.MSG_CHAPTER_NOT_FOUND, ex.getMessage());
        assertEquals(0, dal.insertCalls);
    }

    @Test
    public void addQuestion_zeroChapterId_throws() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.addQuestion(0, "ملائیں", twoGoodPairs()));

        assertEquals(UC6VocabularyMatchingBO.MSG_CHAPTER_INVALID, ex.getMessage());
    }

    // ---------- list and view ----------

    @Test
    public void listQuestions_returnsSavedQuestionsOfTheChapter() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 1);
        seedQuestion(dal, 11, 2);
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        List<UC6VocabularyMatchingQuestionDTO> list = bo.listQuestions(1);

        assertEquals(2, list.size());
    }

    @Test
    public void listQuestions_missingChapter_throws() {
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(new FakeDal());

        assertThrows(BusinessException.class, () -> bo.listQuestions(2));
    }

    @Test
    public void getQuestion_existing_returnsItWithItsPairs() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 1);
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        UC6VocabularyMatchingQuestionDTO q = bo.getQuestion(1, 10);

        assertNotNull(q);
        assertEquals(10, q.getQuestionId());
        assertEquals(2, q.getPairs().size());
    }

    @Test
    public void getQuestion_missing_throwsQuestionNotFound() {
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(new FakeDal());

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.getQuestion(1, 999));

        assertEquals(UC6VocabularyMatchingBO.MSG_QUESTION_NOT_FOUND, ex.getMessage());
    }

    // ---------- edit ----------

    @Test
    public void editQuestion_valid_updatesAndKeepsDisplayOrder() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 5);
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        bo.editQuestion(1, 10, "نیا سوال", Arrays.asList(
                pair("سیب", "سیب"), pair("آم", "آم"), pair("کیلا", "کیلا")));

        assertEquals(1, dal.updateCalls);
        assertEquals("نیا سوال", dal.lastUpdated.getPrompt());
        assertEquals(3, dal.lastUpdated.getPairs().size());
        assertEquals(5, dal.lastUpdated.getDisplayOrder(),
                "Editing must not change the chapter-wide question order.");
    }

    @Test
    public void editQuestion_invalidData_keepsLastValidVersion() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 1);
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        assertThrows(BusinessException.class,
                () -> bo.editQuestion(1, 10, "", twoGoodPairs()));
        assertThrows(BusinessException.class,
                () -> bo.editQuestion(1, 10, "نیا",
                        Arrays.asList(pair("کتاب", "کتاب"))));

        assertEquals(0, dal.updateCalls, "A failed edit must not reach the database.");
        assertEquals("ملائیں", dal.stored.get(0).getPrompt());
        assertEquals(2, dal.stored.get(0).getPairs().size());
    }

    @Test
    public void editQuestion_missingQuestion_throwsQuestionNotFound() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.editQuestion(1, 999, "ملائیں", twoGoodPairs()));

        assertEquals(UC6VocabularyMatchingBO.MSG_QUESTION_NOT_FOUND, ex.getMessage());
        assertEquals(0, dal.updateCalls);
    }

    @Test
    public void editQuestion_daoReportsNothingUpdated_throws() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 1);
        dal.updateResult = false;
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.editQuestion(1, 10, "ملائیں", twoGoodPairs()));

        assertEquals(UC6VocabularyMatchingBO.MSG_QUESTION_NOT_FOUND, ex.getMessage());
    }

    @Test
    public void editQuestion_conflictingPairs_throwsAndDoesNotUpdate() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 1);
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.editQuestion(1, 10, "ملائیں",
                        Arrays.asList(pair("کتاب", "کتاب"), pair("کتاب", "قلم"))));

        assertEquals(UC6VocabularyMatchingBO.MSG_CONFLICTING_PAIR, ex.getMessage());
        assertEquals(0, dal.updateCalls);
    }

    // ---------- delete ----------

    @Test
    public void deleteQuestion_confirmed_removesQuestionAndItsPairs() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 1);
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        bo.deleteQuestion(1, 10, true);

        assertEquals(1, dal.deleteCalls);
        assertTrue(dal.stored.isEmpty());
    }

    @Test
    public void deleteQuestion_cancelled_doesNothing() {
        FakeDal dal = new FakeDal();
        seedQuestion(dal, 10, 1);
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        bo.deleteQuestion(1, 10, false);

        assertEquals(0, dal.deleteCalls);
        assertEquals(1, dal.stored.size());
    }

    @Test
    public void deleteQuestion_missingQuestion_throwsQuestionNotFound() {
        FakeDal dal = new FakeDal();
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(dal);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bo.deleteQuestion(1, 999, true));

        assertEquals(UC6VocabularyMatchingBO.MSG_QUESTION_NOT_FOUND, ex.getMessage());
        assertEquals(0, dal.deleteCalls);
    }

    @Test
    public void deleteQuestion_missingChapter_throws() {
        UC6VocabularyMatchingBO bo = new UC6VocabularyMatchingBO(new FakeDal());

        assertThrows(BusinessException.class, () -> bo.deleteQuestion(2, 10, true));
    }
}