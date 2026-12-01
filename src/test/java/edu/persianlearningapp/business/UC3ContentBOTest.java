package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;

public class UC3ContentBOTest {
    private ContentFakeDALFacade dal;
    private IUC3ContentBO bo;

    @BeforeEach
    void setUp() {
        dal = new ContentFakeDALFacade();
        bo = new UC3ContentBO(dal);
    }

    @Test
    void listsConfiguredComponentsForChapter() {
        assertEquals(Collections.singletonList(dal.component), bo.listConfiguredComponents(1));
    }

    @Test
    void rejectsInvalidAndMissingChapters() {
        assertThrows(BusinessException.class, () -> bo.listConfiguredComponents(0));
        assertThrows(BusinessException.class, () -> bo.listConfiguredComponents(9));
    }

    @Test
    void savesAndReadsPersianAndUrduExactly() {
        String persian = "  می‌روم، سلام!  ";
        String urdu = "آپ کیسے ہیں؟";
        bo.saveContent(1, 7, persian, urdu);
        UC3ComponentContentDTO content = bo.getContent(1, 7);
        assertEquals(7, content.getComponentId());
        assertEquals(persian, content.getPersianContent());
        assertEquals(urdu, content.getUrduContent());
    }

    @Test
    void acceptsEitherLanguageAlone() {
        bo.saveContent(1, 7, null, "اردو");
        assertEquals("اردو", dal.content.getUrduContent());
        bo.saveContent(1, 7, "فارسی", "");
        assertEquals("فارسی", dal.content.getPersianContent());
    }

    @Test
    void rejectsBlankAndInvalidTextBeforeSaving() {
        assertThrows(BusinessException.class, () -> bo.saveContent(1, 7, null, "  "));
        assertThrows(BusinessException.class, () -> bo.saveContent(1, 7, "abc", "اردو"));
        assertThrows(BusinessException.class, () -> bo.saveContent(1, 7, "فارسی", "abc"));
        assertThrows(BusinessException.class, () -> bo.saveContent(1, 7, "؟", null));
        assertNull(dal.content);
    }

    @Test
    void rejectsInvalidAndUnassignedComponents() {
        for (int id : new int[] {0, 8}) {
            assertThrows(BusinessException.class, () -> bo.saveContent(1, id, "سلام", null));
            assertThrows(BusinessException.class, () -> bo.getContent(1, id));
            assertThrows(BusinessException.class, () -> bo.removeContent(1, id));
        }
    }

    @Test
    void reportsFailedSave() {
        dal.allowSave = false;
        assertThrows(BusinessException.class, () -> bo.saveContent(1, 7, "سلام", null));
    }

    @Test
    void removesSavedContentAndReportsMissingContent() {
        bo.saveContent(1, 7, "سلام", null);
        bo.removeContent(1, 7);
        assertNull(bo.getContent(1, 7));
        assertThrows(BusinessException.class, () -> bo.removeContent(1, 7));
    }

    @Test
    void rejectsDigitsInsidePersianText() {
        assertThrows(BusinessException.class,
                () -> bo.saveContent(1, 7, "کتاب۲", "اردو"));
        assertNull(dal.content);
    }

    @Test
    void rejectsCombiningMarksWithoutLetters() {
        assertThrows(BusinessException.class,
                () -> bo.saveContent(1, 7, "ِ", ""));
        assertNull(dal.content);
    }

    @Test
    void rejectsMixedScriptUrdu() {
        assertThrows(BusinessException.class,
                () -> bo.saveContent(1, 7, "سلام", "اردوabc"));
        assertNull(dal.content);
    }

    @Test
    void rejectsEmojiAfterValidLetter() {
        assertThrows(BusinessException.class,
                () -> bo.saveContent(1, 7, "سلام🙂", ""));
        assertNull(dal.content);
    }

    @Test
    void preservesDiacriticsAndLineBreaks() {
        String text = "سَلَام\nدنیا";
        bo.saveContent(1, 7, text, null);
        assertEquals(text, bo.getContent(1, 7).getPersianContent());
    }

    @Test
    void returnsNullBeforeFirstSave() {
        assertNull(bo.getContent(1, 7));
    }

    @Test
    void secondSaveReplacesBothLanguages() {
        bo.saveContent(1, 7, "سلام", "پہلا");
        bo.saveContent(1, 7, "کتاب", "دوسرا");
        UC3ComponentContentDTO saved = bo.getContent(1, 7);
        assertEquals("کتاب", saved.getPersianContent());
        assertEquals("دوسرا", saved.getUrduContent());
    }

    @Test
    void invalidEditPreservesBothLanguages() {
        bo.saveContent(1, 7, "کتاب", "پرانا");
        assertThrows(BusinessException.class,
                () -> bo.saveContent(1, 7, "سلام", "abc"));
        UC3ComponentContentDTO saved = bo.getContent(1, 7);
        assertEquals("کتاب", saved.getPersianContent());
        assertEquals("پرانا", saved.getUrduContent());
    }

    @Test
    void missingChapterCannotRemoveSavedContent() {
        bo.saveContent(1, 7, "سلام", null);
        assertThrows(BusinessException.class, () -> bo.removeContent(9, 7));
        assertEquals("سلام", bo.getContent(1, 7).getPersianContent());
    }

    @Test
    void cannotReadContentThroughAnotherChapter() {
        bo.saveContent(1, 7, "سلام", null);
        assertThrows(BusinessException.class, () -> bo.getContent(9, 7));
    }

    private static class ContentFakeDALFacade extends StubDALFacade {
        private final UC2ChapterComponentDTO component = new UC2ChapterComponentDTO(7, 1, "TEXT", 1);
        private UC3ComponentContentDTO content;
        private boolean allowSave = true;

        @Override
        public UC1ChapterDTO findById(int chapterId) {
            return chapterId == 1 ? new UC1ChapterDTO(1, "Chapter one") : null;
        }

        @Override
        public List<UC2ChapterComponentDTO> findComponentsByChapterId(int chapterId) {
            assertEquals(1, chapterId);
            return Collections.singletonList(component);
        }

        @Override
        public boolean saveContent(int chapterId, int componentId, String persian, String urdu) {
            assertEquals(1, chapterId);
            assertEquals(7, componentId);
            if (allowSave) {
                content = new UC3ComponentContentDTO(componentId, persian, urdu);
            }
            return allowSave;
        }

        @Override
        public UC3ComponentContentDTO findContent(int chapterId, int componentId) {
            assertEquals(1, chapterId);
            assertEquals(7, componentId);
            return content;
        }

        @Override
        public boolean deleteContent(int chapterId, int componentId) {
            assertEquals(1, chapterId);
            assertEquals(7, componentId);
            boolean existed = content != null;
            content = null;
            return existed;
        }
    }
}
