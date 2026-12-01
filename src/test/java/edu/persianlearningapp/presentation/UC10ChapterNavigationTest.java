package edu.persianlearningapp.presentation;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.JOptionPane;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
class UC10ChapterNavigationTest {
    @Test
    void passesOpenedChapterIdWhenLearnerStartsExercise() {
        UC10ChapterReadingDTO reading = createReading();
        List<Integer> openedChapterIds = new ArrayList<>();
        UC10ChapterReadingUI.handleReadingDialogChoice(0, reading, openedChapterIds::add);
        assertEquals(Collections.singletonList(7), openedChapterIds);
    }
    @Test
    void doesNotStartExerciseWhenLearnerClosesReadingDialog() {
        UC10ChapterReadingDTO reading = createReading();
        List<Integer> openedChapterIds = new ArrayList<>();
        UC10ChapterReadingUI.handleReadingDialogChoice(1, reading, openedChapterIds::add);
        UC10ChapterReadingUI.handleReadingDialogChoice(
                JOptionPane.CLOSED_OPTION, reading, openedChapterIds::add);
        assertTrue(openedChapterIds.isEmpty());
    }
    private UC10ChapterReadingDTO createReading() {
        return new UC10ChapterReadingDTO(
                new UC1ChapterDTO(7, "پہلا باب"),
                Collections.emptyList(), Collections.emptyList());
    }
}