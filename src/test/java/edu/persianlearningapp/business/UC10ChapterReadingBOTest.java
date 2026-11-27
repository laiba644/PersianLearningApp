package edu.persianlearningapp.business;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import edu.persianlearningapp.DTO.UC1ChapterDTO;
class UC10ChapterReadingBOTest {
    @Test
    void returnsEmptyListWhenNoChaptersExist() {
        IUC10ChapterReadingBO chapterReadingBO =
                new UC10ChapterReadingBO(new EmptyChapterStub());
        assertTrue(chapterReadingBO.listChapters().isEmpty());
    }
    @Test
    void rejectsInvalidChapterIdWithoutLookingItUp() {
        IUC10ChapterReadingBO chapterReadingBO = new UC10ChapterReadingBO(new EmptyChapterStub());
        assertThrows(BusinessException.class, () -> chapterReadingBO.readChapter(0));
    }
    private static class EmptyChapterStub extends StubDALFacade {
        @Override
        public List<UC1ChapterDTO> findAll() {
            return Collections.emptyList();
        }
        @Override
        public UC1ChapterDTO findById(int chapterId) {
            throw new AssertionError("An invalid chapter ID must not reach the DAL.");
        }
    }
}