package edu.persianlearningapp.business;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.DTO.UC10ChapterReadingDTO;
class UC10ChapterReadingBOTest {
    @Test
    void returnsEmptyListWhenNoChaptersExist() {
        IUC10ChapterReadingBO chapterReadingBO =
                new UC10ChapterReadingBO(new EmptyChapterStub());
        assertTrue(chapterReadingBO.listChapters().isEmpty());
    }
    @Test
    void rejectsInvalidChapterIdWithoutLookingItUp() {
        IUC10ChapterReadingBO chapterReadingBO =
                new UC10ChapterReadingBO(new EmptyChapterStub());
        assertThrows(BusinessException.class, () -> chapterReadingBO.readChapter(0));
    }
    @Test
    void rejectsMissingChapterAfterLookup() {
        StubDALFacade dal = new StubDALFacade() {
            @Override
            public UC1ChapterDTO findById(int chapterId) {
                assertEquals(99, chapterId);
                return null;
            }
        };
        IUC10ChapterReadingBO chapterReadingBO = new UC10ChapterReadingBO(dal);
        BusinessException error = assertThrows(
                BusinessException.class, () -> chapterReadingBO.readChapter(99));
        assertEquals("منتخب باب موجود نہیں ہے۔", error.getMessage());
    }
    @Test
    void returnsSectionsInSavedDisplayOrder() {
        IUC10ChapterReadingBO chapterReadingBO =
                new UC10ChapterReadingBO(new UnorderedSectionsStub());
        UC10ChapterReadingDTO reading = chapterReadingBO.readChapter(7);
        List<UC10ChapterReadingDTO.Section> sections = reading.getSections();
        assertEquals(2, sections.size());
        assertEquals(21, sections.get(0).getComponent().getId());
        assertEquals(22, sections.get(1).getComponent().getId());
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
    private static class UnorderedSectionsStub extends StubDALFacade {
        @Override
        public UC1ChapterDTO findById(int chapterId) {
            return new UC1ChapterDTO(7, "پہلا باب");
        }
        @Override
        public List<UC2ChapterComponentDTO> findComponentsByChapterId(int chapterId) {
            return Arrays.asList(
                    new UC2ChapterComponentDTO(22, 7, "CONTENT", 2),
                    new UC2ChapterComponentDTO(21, 7, "CONTENT", 1));
        }
        @Override
        public UC3ComponentContentDTO findContent(int chapterId, int componentId) {
            return null;
        }
        @Override
        public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int chapterId) {
            return Collections.emptyList();
        }
    }
}