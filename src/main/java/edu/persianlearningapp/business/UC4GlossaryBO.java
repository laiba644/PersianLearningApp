package edu.persianlearningapp.business;
import edu.persianlearningapp.dao.IDALFacade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import edu.persianlearningapp.DTO.LearningEventDTO;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
public class UC4GlossaryBO implements IUC4GlossaryBO {

	private final IDALFacade dal;
	private final LearningEventSource eventSource;

	static final String EVENT_ENTRY_ADDED   = "GLOSSARY_ENTRY_ADDED";
	static final String EVENT_ENTRY_EDITED  = "GLOSSARY_ENTRY_EDITED";
	static final String EVENT_ENTRY_DELETED = "GLOSSARY_ENTRY_DELETED";

	public UC4GlossaryBO(IDALFacade dal) {
	    this(dal, new LearningEventSource());
	}

	public UC4GlossaryBO(IDALFacade dal, LearningEventSource eventSource) {
	    this.dal = dal;
	    this.eventSource = eventSource;
	}

	@Override
	public LearningEventSource getEventSource() {
	    return eventSource;
	}
	private static boolean hasLatin(String s) {
	    for (int i = 0; i < s.length(); i++) {
	        if (Character.UnicodeScript.of(s.charAt(i)) == Character.UnicodeScript.LATIN) {
	            return true;
	        }
	    }
	    return false;
	}

	private void requireNotDuplicate(int chapterId, String word, int ignoreEntryId) {
	    for (UC4GlossaryEntryDTO e : dal.findGlossaryByChapterId(chapterId)) {
	        if (e.getId() != ignoreEntryId && e.getPersianWord().trim().equals(word)) {
	            throw new BusinessException(MSG_DUPLICATE_WORD);
	        }
	    }
	}

    static final int MAX_PERSIAN_LENGTH = 255;

    static final int MAX_URDU_LENGTH = 1000;

  
    static final String MSG_CHAPTER_NOT_FOUND =
        "باب موجود نہیں ہے۔";

    static final String MSG_PERSIAN_BLANK =
        "فارسی لفظ خالی "
        + "نہیں ہو سکتا۔";

    static final String MSG_URDU_BLANK =
        "اردو معنی خالی "
        + "نہیں ہو سکتے۔";

    static final String MSG_PERSIAN_TOO_LONG =
        "فارسی لفظ 255 حروف "
        + "سے زیادہ نہیں "
        + "ہو سکتا۔";

    static final String MSG_URDU_TOO_LONG =
        "اردو معنی 1000 حروف "
        + "سے زیادہ نہیں "
        + "ہو سکتے۔";
    static final String MSG_PERSIAN_LATIN =
    	    "فارسی لفظ میں انگریزی حروف نہیں ہو سکتے۔";

    	static final String MSG_URDU_LATIN =
    	    "اردو معنی میں انگریزی حروف نہیں ہو سکتے۔";
    
    static final String MSG_ENTRY_NOT_FOUND =
        "یہ اندراج اس باب "
        + "میں موجود نہیں۔";
   
    static final String MSG_DUPLICATE_WORD =
        "یہ لفظ اس باب "
        + "میں پہلے سے موجود ہے۔";
    @Override
    public int addEntry(int chapterId, String persianWord, String urduMeaning) {
       
        String word    = trim(persianWord);
        String meaning = trim(urduMeaning);

        validatePersianWord(word);
        validateUrduMeaning(meaning);

        requireChapterExists(chapterId);
        requireNotDuplicate(chapterId, word, 0);
     
        UC4GlossaryEntryDTO entry = new UC4GlossaryEntryDTO(0, chapterId, word, meaning);

        int id = dal.insert(entry);
        eventSource.publish(new LearningEventDTO(EVENT_ENTRY_ADDED, chapterId));
        return id;
    }
    @Override
    public void editEntry(int chapterId, int entryId,
                          String persianWord, String urduMeaning) {
      
        String word    = trim(persianWord);
        String meaning = trim(urduMeaning);

        validatePersianWord(word);
        validateUrduMeaning(meaning);

        requireEntryInChapter(chapterId, entryId);
        requireNotDuplicate(chapterId, word, entryId);
        UC4GlossaryEntryDTO updated = new UC4GlossaryEntryDTO(entryId, chapterId, word, meaning);
        boolean saved = dal.update(updated);

        if (!saved) {
            throw new BusinessException(MSG_ENTRY_NOT_FOUND);
        }
        eventSource.publish(new LearningEventDTO(EVENT_ENTRY_EDITED, chapterId));
    }

    @Override
    public void deleteEntry(int chapterId, int entryId, boolean confirmed) {
        
        if (!confirmed) {
            return;
        }

        requireEntryInChapter(chapterId, entryId);
    
        boolean deleted = dal.delete(chapterId, entryId);
        if (!deleted) {
            throw new BusinessException(MSG_ENTRY_NOT_FOUND);
        }
        eventSource.publish(new LearningEventDTO(EVENT_ENTRY_DELETED, chapterId));
    }
   
    @Override
    public List<UC1ChapterDTO> listChapters() {
        return dal.findAll();
    }

    @Override
    public List<UC4GlossaryEntryDTO> listForAdmin(int chapterId) {
        return dal.findGlossaryByChapterId(chapterId);
    }

    @Override
    public List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode) {
        if (mode == LearningMode.STUDY) {
            return dal.findGlossaryByChapterId(chapterId);
        }
     
        return new ArrayList<UC4GlossaryEntryDTO>();
    }

    private static String trim(String value) {
        return (value == null) ? "" : value.trim();
    }
    private static void validatePersianWord(String word) {
        if (word.isEmpty()) {
            throw new BusinessException(MSG_PERSIAN_BLANK);
        }
        if (hasLatin(word)) {
            throw new BusinessException(MSG_PERSIAN_LATIN);
        }
        if (word.length() > MAX_PERSIAN_LENGTH) {
            throw new BusinessException(MSG_PERSIAN_TOO_LONG);
        }
    }

    private static void validateUrduMeaning(String meaning) {
        if (meaning.isEmpty()) {
            throw new BusinessException(MSG_URDU_BLANK);
        }
        if (meaning.length() > MAX_URDU_LENGTH) {
            throw new BusinessException(MSG_URDU_TOO_LONG);
        }
        if (hasLatin(meaning)) {
            throw new BusinessException(MSG_URDU_LATIN);
        }
    }
    private void requireChapterExists(int chapterId) {
        UC1ChapterDTO chapter = dal.findById(chapterId);
        if (chapter == null) {
            throw new BusinessException(MSG_CHAPTER_NOT_FOUND);
        }
    }
    private void requireEntryInChapter(int chapterId, int entryId) {
        List<UC4GlossaryEntryDTO> entries = dal.findGlossaryByChapterId(chapterId);
        for (UC4GlossaryEntryDTO e : entries) {
            if (e.getId() == entryId) {
                return; 
            }
        }
      
        throw new BusinessException(MSG_ENTRY_NOT_FOUND);
    }
   
}
