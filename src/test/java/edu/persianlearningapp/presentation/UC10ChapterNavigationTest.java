package edu.persianlearningapp.presentation;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.DTO.UC10ChapterReadingDTO;
class UC10ChapterNavigationTest {
    @Test
    void passesOpenedChapterIdWhenLearnerStartsExercise() {
        UC10ChapterReadingDTO reading = new UC10ChapterReadingDTO(
                new UC1ChapterDTO(7, "پہلا باب"),
                Collections.emptyList(), Collections.emptyList());
        List<Integer> openedChapterIds = new ArrayList<>();
        UC10ChapterReadingUI.handleReadingDialogChoice(0, reading, openedChapterIds::add);
        assertEquals(Collections.singletonList(7), openedChapterIds);
    }
}