package edu.persianlearningapp.client;

import java.util.List;

import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public interface IClientBusinessFacade {

    void reconnect();

    int createChapter(String title);

    List<UC1ChapterDTO> listChapters();

    UC1ChapterDTO getChapter(int chapterId);

    UC10ChapterReadingDTO readChapter(int chapterId);

    void renameChapter(int chapterId, String title);

    void deleteChapter(int chapterId, boolean confirmed);

    List<UC2ChapterComponentDTO> getStructure(int chapterId);

    void saveStructure(int chapterId, List<UC2ChapterComponentDTO> components);

    List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId);

    UC3ComponentContentDTO getContent(int chapterId, int componentId);

    void saveContent(int chapterId, int componentId, String persian, String urdu);

    void removeContent(int chapterId, int componentId);

    int addEntry(int chapterId, String persianWord, String urduMeaning);

    void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning);

    void deleteEntry(int chapterId, int entryId, boolean confirmed);

    List<UC4GlossaryEntryDTO> listForAdmin(int chapterId);

    List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode);

    ExerciseConfigurationDTO getExerciseConfiguration(int chapterId);

    void saveExerciseConfiguration(ExerciseConfigurationDTO configuration);

    List<Integer> getQuestionOrder(int chapterId);

    void saveQuestionOrder(int chapterId, List<Integer> questionIds);

    List<UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(int chapterId);

    UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(int chapterId, int questionId);

    int addVocabularyMatchingQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs);

    void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPairDTO> pairs);

    void deleteVocabularyMatchingQuestion(int chapterId, int questionId, boolean confirmed);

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

    boolean isPersianTypingEnabled(int chapterId);

    List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId);

    UC9PersianTypingQuestionDTO getPersianTypingQuestion(int chapterId, int questionId);

    int addPersianTypingQuestion(UC9PersianTypingQuestionDTO question);

    void updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question);

    void deletePersianTypingQuestion(int chapterId, int questionId, boolean confirmed);

    int createMCQ(UC5MultipleChoiceQuestionDTO question);

    List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId);

    UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId);

    void updateMCQ(UC5MultipleChoiceQuestionDTO question);

    void deleteMCQ(int chapterId, int questionId, boolean confirmed);

    ExercisePresentationDTO startExercise(int chapterId);

    UC12ResultsDTO submitExercise(ExerciseSubmissionDTO submission);
}
