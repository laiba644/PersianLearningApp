package edu.persianlearningapp.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.ExerciseChoiceDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;

class UC11ExerciseSessionTest {

    @Test
    void preservesResponsesAcrossNavigationAndBuildsConfirmedSubmissionWithUnanswered() {
        UC11ExerciseSession session = new UC11ExerciseSession(samplePresentation());

        assertEquals(3, session.getQuestionCount());
        assertEquals(0, session.getCurrentQuestionIndex());
        assertEquals(Arrays.asList(101, 102, 103), session.getUnansweredQuestionIds());

        session.saveMultipleChoiceResponse(101, 2);
        session.goToQuestion(1);
        session.saveMatchingResponse(102, Collections.singletonList(
                new ExerciseQuestionSubmissionDTO.MatchingPair(11, 21)));

        session.goToQuestion(0);
        assertEquals(Integer.valueOf(2), session.getResponse(101).getSelectedOptionId());
        assertEquals(Collections.singletonList(103), session.getUnansweredQuestionIds());

        List<Integer> unansweredAtConfirm = session.requestSubmission();
        assertTrue(session.isConfirmingSubmission());
        assertEquals(Collections.singletonList(103), unansweredAtConfirm);

        session.cancelSubmission();
        assertFalse(session.isConfirmingSubmission());
        assertEquals(Integer.valueOf(2), session.getResponse(101).getSelectedOptionId());

        session.requestSubmission();
        ExerciseSubmissionDTO submission = session.buildSubmission();

        assertEquals("ex-42", submission.getExerciseId());
        assertEquals(7, submission.getChapterId());
        assertTrue(submission.isConfirmed());
        assertTrue(session.isSubmitted());
        assertEquals(3, submission.getResponses().size());

        ExerciseQuestionSubmissionDTO q1 = submission.getResponses().get(0);
        assertEquals(101, q1.getQuestionId());
        assertEquals(Integer.valueOf(2), q1.getSelectedOptionId());

        ExerciseQuestionSubmissionDTO q2 = submission.getResponses().get(1);
        assertEquals(102, q2.getQuestionId());
        assertEquals(1, q2.getMatchingPairs().size());

        ExerciseQuestionSubmissionDTO q3 = submission.getResponses().get(2);
        assertEquals(103, q3.getQuestionId());
        assertNull(q3.getSelectedOptionId());
        assertTrue(q3.getMatchingPairs().isEmpty());
        assertNull(q3.getTypedAnswer());
    }

    @Test
    void requiresConfirmationBeforeBuildingSubmission() {
        UC11ExerciseSession session = new UC11ExerciseSession(samplePresentation());
        assertThrows(IllegalStateException.class, session::buildSubmission);
    }

    @Test
    void preservesTypedResponseAcrossNavigationAndIncludesItInSubmission() {
        UC11ExerciseSession session = new UC11ExerciseSession(samplePresentation());
        session.goToQuestion(2);
        session.saveTypedResponse(103, "قلم");
        session.goToQuestion(0);
        session.goToQuestion(2);

        assertEquals("قلم", session.getResponse(103).getTypedAnswer());
        assertFalse(session.getUnansweredQuestionIds().contains(103));

        session.requestSubmission();
        ExerciseSubmissionDTO submission = session.buildSubmission();
        assertEquals("قلم", submission.getResponses().get(2).getTypedAnswer());
    }

    @Test
    void overwritesPreviousMultipleChoiceResponseWhenChanged() {
        UC11ExerciseSession session = new UC11ExerciseSession(samplePresentation());
        session.saveMultipleChoiceResponse(101, 1);
        session.saveMultipleChoiceResponse(101, 2);

        assertEquals(Integer.valueOf(2), session.getResponse(101).getSelectedOptionId());

        session.requestSubmission();
        ExerciseSubmissionDTO submission = session.buildSubmission();
        assertEquals(Integer.valueOf(2), submission.getResponses().get(0).getSelectedOptionId());
    }

    @Test
    void goToQuestionThrowsIllegalArgumentExceptionForOutOfRangeIndex() {
        UC11ExerciseSession session = new UC11ExerciseSession(samplePresentation());
        session.goToQuestion(1);

        assertThrows(IllegalArgumentException.class, () -> session.goToQuestion(-1));
        assertEquals(1, session.getCurrentQuestionIndex());

        assertThrows(IllegalArgumentException.class, () -> session.goToQuestion(3));
        assertEquals(1, session.getCurrentQuestionIndex());
    }

    @Test
    void cancelSubmissionBlocksBuildingAndKeepsSubmittedFalse() {
        UC11ExerciseSession session = new UC11ExerciseSession(samplePresentation());
        session.requestSubmission();
        session.cancelSubmission();

        assertThrows(IllegalStateException.class, session::buildSubmission);
        assertFalse(session.isSubmitted());
    }

    private ExercisePresentationDTO samplePresentation() {
        ExerciseQuestionPresentationDTO mcq = ExerciseQuestionPresentationDTO.forMultipleChoice(
                101, 7, "سوال اول", 1,
                Arrays.asList(new ExerciseChoiceDTO(1, "الف"), new ExerciseChoiceDTO(2, "ب")));

        ExerciseQuestionPresentationDTO matching = ExerciseQuestionPresentationDTO.forMatching(
                102, 7, "ملاپ کریں", 2,
                Collections.singletonList(new ExerciseChoiceDTO(11, "آب")),
                Collections.singletonList(new ExerciseChoiceDTO(21, "پانی")));

        ExerciseQuestionPresentationDTO typing = ExerciseQuestionPresentationDTO.forTypedAnswer(
                103, 7, ExerciseTypeEnum.PERSIAN_TYPING, "قلم لکھیں", 3);

        return new ExercisePresentationDTO("ex-42", 7, "پہلا باب", Arrays.asList(mcq, matching, typing));
    }
}
