package edu.persianlearningapp.business;
import edu.persianlearningapp.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.DTO.ChapterComponentDTO;
import edu.persianlearningapp.DTO.ComponentContentDTO;
import edu.persianlearningapp.DTO.GlossaryEntryDTO;
import edu.persianlearningapp.DTO.LearningMode;
import edu.persianlearningapp.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.DTO.UC7SentenceCompletionQuestionDTO;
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
    ExerciseConfigurationDTO getExerciseConfiguration(int chapterId);
    void saveExerciseConfiguration(ExerciseConfigurationDTO configuration);
    List<Integer> getQuestionOrder(int chapterId);
    void saveQuestionOrder(int chapterId, List<Integer> questionIds);
    List<UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(int chapterId);
    UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(int chapterId, int questionId);
    int addVocabularyMatchingQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs);
    void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPairDTO> pairs);
    void deleteVocabularyMatchingQuestion(int chapterId, int questionId, boolean confirmed);
    void addObserver(Observer observer);
    void removeObserver(Observer observer);

    boolean isSentenceCompletionEnabled(int chapterId);
    List<UC7SentenceCompletionQuestionDTO> listSentenceCompletionQuestions(int chapterId);
    UC7SentenceCompletionQuestionDTO getSentenceCompletionQuestion(int questionId);
    int addSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question);
    void updateSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question);
    void deleteSentenceCompletionQuestion(int chapterId, int questionId, boolean confirmed);

    boolean isTranslationEnabled(int chapterId);
    List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId);
    UC8TranslationQuestionDTO getTranslationQuestion(int questionId);
    int addTranslationQuestion(UC8TranslationQuestionDTO question);
    void updateTranslationQuestion(UC8TranslationQuestionDTO question);
    void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed);
    int createMCQ(UC5MultipleChoiceQuestionDTO question);
    List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId);
    UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId);
    void updateMCQ(UC5MultipleChoiceQuestionDTO question);
    void deleteMCQ(int chapterId, int questionId, boolean confirmed);
}
