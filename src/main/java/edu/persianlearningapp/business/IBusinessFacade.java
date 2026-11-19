package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.ChapterComponent;
import edu.persianlearningapp.DTO.ComponentContent;
import edu.persianlearningapp.DTO.GlossaryEntry;
import edu.persianlearningapp.DTO.LearningMode;
import edu.persianlearningapp.DTO.ExerciseConfiguration;
import java.util.List;

public interface IBusinessFacade {
    int createChapter(String title);
    List<ChapterDTO> listChapters();
    ChapterDTO getChapter(int chapterId);
    void renameChapter(int chapterId, String title);
    void deleteChapter(int chapterId, boolean confirmed);

    List<ChapterComponent> getStructure(int chapterId);
    void saveStructure(int chapterId, List<ChapterComponent> components);

    List<ChapterComponent> listConfiguredComponents(int chapterId);
    ComponentContent getContent(int chapterId, int componentId);
    void saveContent(int chapterId, int componentId, String persian, String urdu);
    void removeContent(int chapterId, int componentId);

    int addEntry(int chapterId, String persianWord, String urduMeaning);
    void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning);
    void deleteEntry(int chapterId, int entryId, boolean confirmed);
    List<GlossaryEntry> listForAdmin(int chapterId);
    List<GlossaryEntry> listForLearner(int chapterId, LearningMode mode);
    ExerciseConfiguration getExerciseConfiguration(int chapterId);
    void saveExerciseConfiguration(ExerciseConfiguration configuration);
    List<Integer> getQuestionOrder(int chapterId);
    void saveQuestionOrder(int chapterId, List<Integer> questionIds);
}
