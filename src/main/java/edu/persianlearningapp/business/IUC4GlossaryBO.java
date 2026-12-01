package edu.persianlearningapp.business;

import java.util.List;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

public interface IUC4GlossaryBO {
    LearningEventSource getEventSource();
    int addEntry(int chapterId, String persianWord, String urduMeaning);
    void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning);
    void deleteEntry(int chapterId, int entryId, boolean confirmed);
    List<UC1ChapterDTO> listChapters();
    List<UC4GlossaryEntryDTO> listForAdmin(int chapterId);
    List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode);
}
