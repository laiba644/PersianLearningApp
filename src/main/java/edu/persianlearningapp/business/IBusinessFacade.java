package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.ChapterComponentDTO;
import edu.persianlearningapp.DTO.ComponentContentDTO;
import edu.persianlearningapp.DTO.GlossaryEntryDTO;
import edu.persianlearningapp.DTO.LearningMode;
import edu.persianlearningapp.DTO.ExerciseConfiguration;
import edu.persianlearningapp.DTO.UC8TranslationQuestionDTO;
import java.util.List;
import edu.persianlearningapp.observer.Observer;
public interface IBusinessFacade {
    int createChapter(String title);
    List<ChapterDTO> listChapters();
    ChapterDTO getChapter(int chapterId);
    void renameChapter(int chapterId, String title);
    void deleteChapter(int chapterId, boolean confirmed);

    List<ChapterComponentDTO> getStructure(int chapterId);
    void saveStructure(int chapterId, List<ChapterComponentDTO> components);

    List<ChapterComponentDTO> listConfiguredComponents(int chapterId);
    ComponentContentDTO getContent(int chapterId, int componentId);
    void saveContent(int chapterId, int componentId, String persian, String urdu);
    void removeContent(int chapterId, int componentId);

    int addEntry(int chapterId, String persianWord, String urduMeaning);
    void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning);
    void deleteEntry(int chapterId, int entryId, boolean confirmed);
    List<GlossaryEntryDTO> listForAdmin(int chapterId);
    List<GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode);
    ExerciseConfiguration getExerciseConfiguration(int chapterId);
    void saveExerciseConfiguration(ExerciseConfiguration configuration);
    List<Integer> getQuestionOrder(int chapterId);
    void saveQuestionOrder(int chapterId, List<Integer> questionIds);
    void addObserver(Observer observer);
    void removeObserver(Observer observer);

    boolean isTranslationEnabled(int chapterId);
    List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId);
    UC8TranslationQuestionDTO getTranslationQuestion(int questionId);
    int addTranslationQuestion(UC8TranslationQuestionDTO question);
    void updateTranslationQuestion(UC8TranslationQuestionDTO question);
    void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed);
}
