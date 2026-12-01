package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

public class UC1ChapterBOTest {

    private RecordingDAL dal;
    private LearningEventSource events;
    private IUC1ChapterBO chapterBO;
    private int eventCount;

    @BeforeEach
    public void setUp() {
        dal = new RecordingDAL();
        events = new LearningEventSource();
        chapterBO = new UC1ChapterBO(dal, events);
        eventCount = 0;

        events.addObserver(new Observer() {
            @Override
            public void update(Observable subject) {
                eventCount++;
            }
        });
    }

    @Test
    public void createChapterTrimsTitleSavesChapterAndPublishesEvent() {
        int id = chapterBO.createChapter("  درسِ فارسی  ");

        assertEquals(1, id);
        assertEquals("درسِ فارسی", dal.insertedChapter.getTitle());
        assertEquals(1, dal.insertCalls);
        assertEquals(1, eventCount);
    }

    @Test
    public void createChapterPreservesPersianAndUrduTitle() {
        String title = "درس فارسی اور اردو سبق";

        chapterBO.createChapter(title);

        assertEquals(title, dal.insertedChapter.getTitle());
    }

    @Test
    public void createChapterRejectsNullTitle() {
        assertThrows(BusinessException.class, () -> chapterBO.createChapter(null));

        assertEquals(0, dal.insertCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void createChapterRejectsEmptyTitle() {
        assertThrows(BusinessException.class, () -> chapterBO.createChapter(""));

        assertEquals(0, dal.insertCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void createChapterRejectsWhitespaceOnlyTitle() {
        assertThrows(BusinessException.class, () -> chapterBO.createChapter("   "));

        assertEquals(0, dal.insertCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void createChapterRejectsTitleLongerThan255Characters() {
        StringBuilder longTitle = new StringBuilder();
        for (int i = 0; i < 256; i++) {
            longTitle.append('ا');
        }

        assertThrows(BusinessException.class,
                () -> chapterBO.createChapter(longTitle.toString()));

        assertEquals(0, dal.insertCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void listChaptersReturnsSavedChapters() {
        dal.addChapter(1, "Chapter One");
        dal.addChapter(2, "Chapter Two");

        List<UC1ChapterDTO> chapters = chapterBO.listChapters();

        assertEquals(2, chapters.size());
        assertEquals("Chapter One", chapters.get(0).getTitle());
        assertEquals("Chapter Two", chapters.get(1).getTitle());
    }

    @Test
    public void getChapterReturnsChapterWhenItExists() {
        dal.addChapter(5, "Existing Chapter");

        UC1ChapterDTO result = chapterBO.getChapter(5);

        assertEquals(5, result.getId());
        assertEquals("Existing Chapter", result.getTitle());
    }

    @Test
    public void getChapterThrowsErrorWhenChapterDoesNotExist() {
        assertThrows(BusinessException.class, () -> chapterBO.getChapter(99));
    }

    @Test
    public void renameChapterRejectsBlankTitleAndKeepsOldTitle() {
        UC1ChapterDTO existing = dal.addChapter(3, "Original Title");

        assertThrows(BusinessException.class,
                () -> chapterBO.renameChapter(3, "   "));

        assertEquals("Original Title", existing.getTitle());
        assertEquals(0, dal.updateCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void renameChapterUpdatesTitleAndPublishesEvent() {
        dal.addChapter(3, "Original Title");

        chapterBO.renameChapter(3, "نیا عنوان");

        assertEquals("نیا عنوان", dal.findById(3).getTitle());
        assertEquals(1, dal.updateCalls);
        assertEquals(1, eventCount);
    }

    @Test
    public void renameChapterThrowsErrorWhenChapterDoesNotExist() {
        assertThrows(BusinessException.class,() -> chapterBO.renameChapter(99, "نیا عنوان"));
        assertEquals(0, dal.updateCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void deleteChapterDoesNothingWhenNotConfirmed() {
        dal.addChapter(4, "Keep This Chapter");

        chapterBO.deleteChapter(4, false);

        assertNotNull(dal.findById(4));
        assertEquals(0, dal.deleteCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void deleteChapterDeletesChapterAndPublishesEventWhenConfirmed() {
        dal.addChapter(4, "Delete This Chapter");

        chapterBO.deleteChapter(4, true);

        assertNull(dal.findById(4));
        assertEquals(1, dal.deleteCalls);
        assertEquals(1, eventCount);
    }

    @Test
    public void deleteChapterThrowsErrorWhenChapterDoesNotExist() {
        assertThrows(BusinessException.class,
                () -> chapterBO.deleteChapter(99, true));

        assertEquals(0, eventCount);
    }

    /**
     * Small in-memory DAL for UC1ChapterBO unit tests.
     * It records chapter operations and does not use MySQL.
     */
    private static class RecordingDAL extends StubDALFacade {
        private final List<UC1ChapterDTO> chapters = new ArrayList<UC1ChapterDTO>();
        private UC1ChapterDTO insertedChapter;
        private int insertCalls;
        private int updateCalls;
        private int deleteCalls;

        @Override
        public int insert(UC1ChapterDTO chapter) {
            insertCalls++;
            insertedChapter = chapter;
            return 1;
        }
        @Override
        public List<UC1ChapterDTO> findAll() {
            return new ArrayList<UC1ChapterDTO>(chapters);
        }
        @Override
        public UC1ChapterDTO findById(int chapterId) {
            for (UC1ChapterDTO chapter : chapters) {
                if (chapter.getId() == chapterId) {
                    return chapter;
                }
            }
            return null;
        }
        @Override
        public boolean updateTitle(int chapterId, String title) {
            updateCalls++;
            if (failUpdate) {
                return false;
            }
            UC1ChapterDTO chapter = findById(chapterId);
            if (chapter == null) {
                return false;
            }
            chapter.setTitle(title);
            return true;
        }
        @Override
        public boolean deleteById(int chapterId) {
            deleteCalls++;
            UC1ChapterDTO chapter = findById(chapterId);
            return chapter != null && chapters.remove(chapter);
        }
        private UC1ChapterDTO addChapter(int id, String title) {
            UC1ChapterDTO chapter = new UC1ChapterDTO(id, title);
            chapters.add(chapter);
            return chapter;
        }
        private boolean failUpdate;
        @Override
        public boolean existsByTitleExceptId(String title, int excludedChapterId) {
            for (UC1ChapterDTO chapter : chapters) {
                if (chapter.getId() != excludedChapterId && title.equals(chapter.getTitle())) {
                    return true;
                }
            }
            return false;
        }
    }
    @Test
    public void createChapterAcceptsTitleWithExactly255Characters() {
        StringBuilder title = new StringBuilder();
        for (int i = 0; i < 255; i++) {
            title.append('ا');
        }

        chapterBO.createChapter(title.toString());
        assertEquals(title.toString(), dal.insertedChapter.getTitle());
    }

    @Test
    public void createChapterRejectsUnsupportedScript() {
        assertThrows(BusinessException.class, () -> chapterBO.createChapter("New Title"));
        assertEquals(0, dal.insertCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void createChapterRejectsAllowedPunctuationWithoutLetters() {
        assertThrows(BusinessException.class, () -> chapterBO.createChapter("؟۔"));
        assertEquals(0, dal.insertCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void createChapterRejectsDuplicateTitleAfterTrimming() {
        dal.addChapter(1, "پہلا باب");
        assertThrows(BusinessException.class, () -> chapterBO.createChapter("  پہلا باب  "));
        assertEquals(0, dal.insertCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void getChapterRejectsZeroIdBeforeLookup() {
        dal.addChapter(0, "آزمائشی باب");
        assertThrows(BusinessException.class, () -> chapterBO.getChapter(0));
    }

    @Test
    public void renameChapterRejectsTitleUsedByAnotherChapter() {
        UC1ChapterDTO existing = dal.addChapter(3, "پرانا عنوان");
        dal.addChapter(4, "دوسرا باب");
        assertThrows(BusinessException.class,() -> chapterBO.renameChapter(3, "دوسرا باب"));
        assertEquals("پرانا عنوان", existing.getTitle());
        assertEquals(0, dal.updateCalls);
        assertEquals(0, eventCount);
    }

    @Test
    public void renameChapterReportsFailedDaoUpdateWithoutPublishingEvent() {
        UC1ChapterDTO existing = dal.addChapter(3, "پرانا عنوان");
        dal.failUpdate = true;
        assertThrows(BusinessException.class,() -> chapterBO.renameChapter(3, "نیا عنوان"));
        assertEquals("پرانا عنوان", existing.getTitle());
        assertEquals(1, dal.updateCalls);
        assertEquals(0, eventCount);
    }
}