package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.GlossaryEntryDTO;
import edu.persianlearningapp.DTO.LearningMode;
import java.util.List;
import edu.persianlearningapp.observer.LearningEventSource;

public interface IUC4GlossaryBO {
    LearningEventSource getEventSource();
    int addEntry(int chapterId, String persianWord, String urduMeaning);
    void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning);
    void deleteEntry(int chapterId, int entryId, boolean confirmed);
    List<ChapterDTO> listChapters();
    List<GlossaryEntryDTO> listForAdmin(int chapterId);
    List<GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode);
}
