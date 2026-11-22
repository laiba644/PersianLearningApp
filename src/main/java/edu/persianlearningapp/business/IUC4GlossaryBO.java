package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.DTO.LearningMode;
import java.util.List;
import edu.persianlearningapp.observer.LearningEventSource;

public interface IUC4GlossaryBO {
    LearningEventSource getEventSource();
    int addEntry(int chapterId, String persianWord, String urduMeaning);
    void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning);
    void deleteEntry(int chapterId, int entryId, boolean confirmed);
    List<UC1ChapterDTO> listChapters();
    List<UC4GlossaryEntryDTO> listForAdmin(int chapterId);
    List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode);
}
