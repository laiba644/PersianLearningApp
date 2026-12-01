package edu.persianlearningapp.business;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observable;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

public class UC4GlossaryBOTest {

  
    private StubDALFacade stubWithChapter1() {
        return new StubDALFacade() {
            @Override
            public UC1ChapterDTO findById(int id) {
                return (id == 1) ? new UC1ChapterDTO(1, "Test Chapter") : null;
            }
        };
    }
    @Test
    public void addEntry_valid_returnsGeneratedId() {
        // Stub: chapter 1 exists; insert returns id 42.
        StubDALFacade stub = new StubDALFacade() {
            @Override
            public UC1ChapterDTO findById(int id) {
                return new UC1ChapterDTO(1, "Ch");
            }
            @Override
            public int insert(UC4GlossaryEntryDTO entry) {
                return 42;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);

        int id = bo.addEntry(1,
            "کتاب",
            "کتاب");

        assertEquals(42, id, "addEntry must return the id given by the DAO.");
    }
    @Test
    public void addEntry_blankPersian_throwsBusinessException() {
        IUC4GlossaryBO bo = new UC4GlossaryBO(stubWithChapter1());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            
            bo.addEntry(1, "   ",
                "اردو معنی")
        );

        assertEquals(UC4GlossaryBO.MSG_PERSIAN_BLANK, ex.getMessage(),
            "Error message must exactly match the Persian-blank constant.");
    }

    @Test
    public void addEntry_blankUrdu_throwsBusinessException() {
        IUC4GlossaryBO bo = new UC4GlossaryBO(stubWithChapter1());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            // (tree in Persian) is valid; Urdu is blank.
            bo.addEntry(1, "درخت", "")
        );

        assertEquals(UC4GlossaryBO.MSG_URDU_BLANK, ex.getMessage(),
            "Error message must exactly match the Urdu-blank constant.");
    }

   
    @Test
    public void addEntry_bothBlank_throwsPersianBlankFirst() {
        IUC4GlossaryBO bo = new UC4GlossaryBO(stubWithChapter1());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            bo.addEntry(1, "", "")
        );

        assertEquals(UC4GlossaryBO.MSG_PERSIAN_BLANK, ex.getMessage(),
            "Persian word is validated before Urdu meaning.");
    }

   
    @Test
    public void addEntry_whitespaceOnly_treatedAsBlank() {
        IUC4GlossaryBO bo = new UC4GlossaryBO(stubWithChapter1());

        assertThrows(BusinessException.class, () ->
            bo.addEntry(1, "\t\n", "\t\n"),
            "Tab and newline only must be treated as blank."
        );
    }


    @Test
    public void addEntry_persianAtMaxLength_succeeds() {
        // Build a 255-character string using the letter 'a'.
    	String word255 = repeat("ب", UC4GlossaryBO.MAX_PERSIAN_LENGTH);

        StubDALFacade stub = new StubDALFacade() {
            @Override public UC1ChapterDTO findById(int id) { return new UC1ChapterDTO(1, "Ch"); }
            @Override public int insert(UC4GlossaryEntryDTO e) { return 1; }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        assertDoesNotThrow(() ->
        bo.addEntry(1, word255, "معنی")
        );
    }

    @Test
    public void addEntry_persianOneOverMaxLength_throws() {
        String word256 = repeat("ب", UC4GlossaryBO.MAX_PERSIAN_LENGTH + 1);

        IUC4GlossaryBO bo = new UC4GlossaryBO(stubWithChapter1());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            bo.addEntry(1, word256, "معنی")
        );

        assertEquals(UC4GlossaryBO.MSG_PERSIAN_TOO_LONG, ex.getMessage());
    }

    @Test
    public void addEntry_urduAtMaxLength_succeeds() {
        String meaning1000 = repeat("ب", UC4GlossaryBO.MAX_URDU_LENGTH);

        StubDALFacade stub = new StubDALFacade() {
            @Override public UC1ChapterDTO findById(int id) { return new UC1ChapterDTO(1, "Ch"); }
            @Override public int insert(UC4GlossaryEntryDTO e) { return 1; }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        assertDoesNotThrow(() ->
            bo.addEntry(1, "لفظ", meaning1000)
        );
    }

    @Test
    public void addEntry_urduOneOverMaxLength_throws() {
        String meaning1001 = repeat("ب", UC4GlossaryBO.MAX_URDU_LENGTH + 1);

        IUC4GlossaryBO bo = new UC4GlossaryBO(stubWithChapter1());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            bo.addEntry(1, "لفظ", meaning1001)
        );

        assertEquals(UC4GlossaryBO.MSG_URDU_TOO_LONG, ex.getMessage());
    }

    @Test
    public void addEntry_chapterNotFound_throws() {
        // Default StubDALFacade.findById returns null for every id.
        IUC4GlossaryBO bo = new UC4GlossaryBO(new StubDALFacade());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            bo.addEntry(99, "لفظ", "معنی")
        );

        assertEquals(UC4GlossaryBO.MSG_CHAPTER_NOT_FOUND, ex.getMessage());
    }
    @Test
    public void editEntry_valid_updatesEntry() {
        // The store holds the entry we are going to edit.
        MemoryStore store = new MemoryStore();
        store.add(new UC4GlossaryEntryDTO(10, 1, "old-word", "old-meaning"));

        StubDALFacade stub = new StubDALFacade() {
            @Override public UC1ChapterDTO findById(int id) { return new UC1ChapterDTO(1, "Ch"); }

            @Override
            public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int chapterId) {
                return store.allForChapter(chapterId);
            }

            @Override
            public boolean update(UC4GlossaryEntryDTO entry) {
                store.replace(entry);   // save new values in memory
                return true;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        bo.editEntry(1, 10,
            "آب",             
            "پانی"); 

        UC4GlossaryEntryDTO saved = store.findById(10);
        assertNotNull(saved, "Entry must still exist after edit.");
        assertEquals("آب",             saved.getPersianWord());
        assertEquals("پانی", saved.getUrduMeaning());
    }

    @Test
    public void editEntry_invalidData_doesNotCallUpdate() {
        boolean[] updateCalled = {false};

        MemoryStore store = new MemoryStore();
        store.add(new UC4GlossaryEntryDTO(10, 1, "original-word", "original-meaning"));

        StubDALFacade stub = new StubDALFacade() {
            @Override
            public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int id) {
                return store.allForChapter(id);
            }
            @Override
            public boolean update(UC4GlossaryEntryDTO entry) {
                updateCalled[0] = true;  // should never reach here
                return true;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);

        assertThrows(BusinessException.class, () ->
            bo.editEntry(1, 10, "", "valid meaning")
        );

        assertFalse(updateCalled[0], "update() must NOT be called when validation fails.");
    }

   
    @Test
    public void editEntry_entryBelongsToOtherChapter_throws() {
        StubDALFacade stub = new StubDALFacade() {
            @Override
            public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int chapterId) {
                if (chapterId == 99) {
                    List<UC4GlossaryEntryDTO> list = new ArrayList<UC4GlossaryEntryDTO>();
                    list.add(new UC4GlossaryEntryDTO(10, 99, "word", "meaning"));
                    return list;
                }
                return Collections.<UC4GlossaryEntryDTO>emptyList();
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);

        BusinessException ex = assertThrows(BusinessException.class, () ->
            bo.editEntry(1, 10, "لفظ", "معنی")
        );

        assertEquals(UC4GlossaryBO.MSG_ENTRY_NOT_FOUND, ex.getMessage());
    }
    @Test
    public void deleteEntry_confirmed_callsDelete() {
        boolean[] deleteCalled = {false};

        StubDALFacade stub = new StubDALFacade() {
            @Override
            public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int id) {
                List<UC4GlossaryEntryDTO> list = new ArrayList<UC4GlossaryEntryDTO>();
                list.add(new UC4GlossaryEntryDTO(5, 1, "word", "meaning"));
                return list;
            }
            @Override
            public boolean delete(int chapterId, int entryId) {
                deleteCalled[0] = true;
                return true;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        bo.deleteEntry(1, 5, true); 

        assertTrue(deleteCalled[0], "delete() must be called when confirmed=true.");
    }
    @Test
    public void deleteEntry_notConfirmed_doesNotCallDelete() {
        boolean[] deleteCalled = {false};

        StubDALFacade stub = new StubDALFacade() {
            @Override
            public boolean delete(int chapterId, int entryId) {
                deleteCalled[0] = true;
                return true;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        bo.deleteEntry(1, 5, false); // confirmed = false

        assertFalse(deleteCalled[0], "delete() must NOT be called when confirmed=false.");
    }

    @Test
    public void deleteEntry_unknownEntry_throws() {
        // The chapter's glossary is empty — entry 99 is not there.
        IUC4GlossaryBO bo = new UC4GlossaryBO(new StubDALFacade());

        BusinessException ex = assertThrows(BusinessException.class, () ->
            bo.deleteEntry(1, 99, true)
        );

        assertEquals(UC4GlossaryBO.MSG_ENTRY_NOT_FOUND, ex.getMessage());
    }

    @Test
    public void listForAdmin_returnsOnlyRequestedChaptersEntries() {
        StubDALFacade stub = new StubDALFacade() {
            @Override
            public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int chapterId) {
                List<UC4GlossaryEntryDTO> list = new ArrayList<UC4GlossaryEntryDTO>();
                if (chapterId == 1) {
                    list.add(new UC4GlossaryEntryDTO(1, 1, "word-A", "meaning-A"));
                    list.add(new UC4GlossaryEntryDTO(2, 1, "word-B", "meaning-B"));
                } else if (chapterId == 2) {
                    list.add(new UC4GlossaryEntryDTO(3, 2, "word-C", "meaning-C"));
                }
                return list;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        List<UC4GlossaryEntryDTO> result = bo.listForAdmin(1);

        assertEquals(2, result.size(), "listForAdmin(1) must return exactly 2 entries.");
        assertEquals(1, result.get(0).getChapterId());
        assertEquals(1, result.get(1).getChapterId());
    }
    @Test
    public void listForLearner_studyMode_returnsEntries() {
        StubDALFacade stub = new StubDALFacade() {
            @Override
            public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int id) {
                List<UC4GlossaryEntryDTO> list = new ArrayList<UC4GlossaryEntryDTO>();
                list.add(new UC4GlossaryEntryDTO(1, 1, "word", "meaning"));
                return list;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        List<UC4GlossaryEntryDTO> result = bo.listForLearner(1, LearningMode.STUDY);

        assertFalse(result.isEmpty(), "STUDY mode must return glossary entries.");
    }
    @Test
    public void listForLearner_examMode_returnsEmptyList() {
        // Even if the DAO has entries, EXAM mode must hide them.
        StubDALFacade stub = new StubDALFacade() {
            @Override
            public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int id) {
                List<UC4GlossaryEntryDTO> list = new ArrayList<UC4GlossaryEntryDTO>();
                list.add(new UC4GlossaryEntryDTO(1, 1, "word", "meaning"));
                return list;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        List<UC4GlossaryEntryDTO> result = bo.listForLearner(1, LearningMode.EXAM);

        assertTrue(result.isEmpty(), "EXAM mode must return an empty list.");
    }
    @Test
    public void addEntry_persianAndUrduTextPreservedExactly() {
        final String persian = "آزمایش"; // آزمایش
        final String urdu    = "اِمتحان"; // اِمتحان

        UC4GlossaryEntryDTO[] captured = {null};

        StubDALFacade stub = new StubDALFacade() {
            @Override public UC1ChapterDTO findById(int id) { return new UC1ChapterDTO(1, "Ch"); }
            @Override
            public int insert(UC4GlossaryEntryDTO entry) {
                captured[0] = entry;
                return 1;
            }
        };

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub);
        bo.addEntry(1, persian, urdu);

        assertNotNull(captured[0], "insert() must have been called.");
        assertEquals(persian, captured[0].getPersianWord(),
            "Persian word must be preserved byte-for-byte.");
        assertEquals(urdu, captured[0].getUrduMeaning(),
            "Urdu meaning must be preserved byte-for-byte.");
    }
    private static class MemoryStore {

        private final List<UC4GlossaryEntryDTO> entries = new ArrayList<UC4GlossaryEntryDTO>();

        void add(UC4GlossaryEntryDTO entry) {
            entries.add(entry);
        }

        List<UC4GlossaryEntryDTO> allForChapter(int chapterId) {
            List<UC4GlossaryEntryDTO> result = new ArrayList<UC4GlossaryEntryDTO>();
            for (UC4GlossaryEntryDTO e : entries) {
                if (e.getChapterId() == chapterId) {
                    result.add(e);
                }
            }
            return result;
        }

        UC4GlossaryEntryDTO findById(int id) {
            for (UC4GlossaryEntryDTO e : entries) {
                if (e.getId() == id) {
                    return e;
                }
            }
            return null;
        }
        void replace(UC4GlossaryEntryDTO updated) {
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).getId() == updated.getId()) {
                    entries.set(i, updated);
                    return;
                }
            }
        }

        void remove(int id) {
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).getId() == id) {
                    entries.remove(i);
                    return;
                }
            }
        }
    }
    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder(s.length() * n);
        for (int i = 0; i < n; i++) {
            sb.append(s);
        }
        return sb.toString();
    }
    @Test
    public void addEntry_notifiesObserver() {
        StubDALFacade stub = new StubDALFacade() {
        	@Override 
        	public UC1ChapterDTO findById(int id) { return new UC1ChapterDTO(1, "Ch");
        	}
            @Override public int insert(UC4GlossaryEntryDTO e) { return 1; }
        };

        LearningEventSource source = new LearningEventSource();
        final int[] calls = {0};
        source.addObserver(new Observer() {
            @Override
            public void update(Observable s) { calls[0]++; }
        });

        IUC4GlossaryBO bo = new UC4GlossaryBO(stub, source);
        bo.addEntry(1, "کتاب", "کتاب");

        assertEquals(1, calls[0], "Observer must be notified exactly once.");
        assertEquals("GLOSSARY_ENTRY_ADDED", source.getLatestEvent().getType());
        assertEquals(1, source.getLatestEvent().getChapterId());
    }
}
