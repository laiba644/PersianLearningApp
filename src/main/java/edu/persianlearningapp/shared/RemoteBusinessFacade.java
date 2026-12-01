
package edu.persianlearningapp.shared;

import java.rmi.Remote;
import java.rmi.RemoteException;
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

public interface RemoteBusinessFacade extends Remote {

    // Contract version and concurrency

    String getContractVersion()
            throws RemoteException;

    String getChapterRevision(int chapterId)
            throws RemoteException, RemoteBusinessException;


    // UC-01: Chapter Management

    int createChapter(String title)
            throws RemoteException, RemoteBusinessException;

    List<UC1ChapterDTO> listChapters()
            throws RemoteException, RemoteBusinessException;

    UC1ChapterDTO getChapter(int chapterId)
            throws RemoteException, RemoteBusinessException;

    void renameChapter(int chapterId, String title,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void deleteChapter(int chapterId, boolean confirmed,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-02: Chapter Structure Management

    List<UC2ChapterComponentDTO> getStructure(int chapterId)
            throws RemoteException, RemoteBusinessException;

    void saveStructure(int chapterId,
            List<UC2ChapterComponentDTO> components,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-03: Content Management

    List<UC2ChapterComponentDTO> listConfiguredComponents(
            int chapterId)
            throws RemoteException, RemoteBusinessException;

    UC3ComponentContentDTO getContent(
            int chapterId, int componentId)
            throws RemoteException, RemoteBusinessException;

    void saveContent(int chapterId, int componentId,
            String persian, String urdu,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void removeContent(int chapterId, int componentId,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-04: Glossary Management

    int addEntry(int chapterId, String persianWord,
            String urduMeaning, String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void editEntry(int chapterId, int entryId,
            String persianWord, String urduMeaning,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void deleteEntry(int chapterId, int entryId,
            boolean confirmed, String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    List<UC4GlossaryEntryDTO> listForAdmin(int chapterId)
            throws RemoteException, RemoteBusinessException;

    List<UC4GlossaryEntryDTO> listForLearner(
            int chapterId, LearningMode mode)
            throws RemoteException, RemoteBusinessException;


    // Exercise Configuration and Question Ordering

    ExerciseConfigurationDTO getExerciseConfiguration(
            int chapterId)
            throws RemoteException, RemoteBusinessException;

    void saveExerciseConfiguration(
            ExerciseConfigurationDTO configuration,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    List<Integer> getQuestionOrder(int chapterId)
            throws RemoteException, RemoteBusinessException;

    void saveQuestionOrder(int chapterId,
            List<Integer> questionIds,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-05: Multiple Choice Questions

    int createMCQ(UC5MultipleChoiceQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId)
            throws RemoteException, RemoteBusinessException;

    UC5MultipleChoiceQuestionDTO getMCQ(
            int chapterId, int questionId)
            throws RemoteException, RemoteBusinessException;

    void updateMCQ(UC5MultipleChoiceQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void deleteMCQ(int chapterId, int questionId,
            boolean confirmed, String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-06: Vocabulary Matching Questions

    List<UC6VocabularyMatchingQuestionDTO>
            listVocabularyMatchingQuestions(int chapterId)
            throws RemoteException, RemoteBusinessException;

    UC6VocabularyMatchingQuestionDTO
            getVocabularyMatchingQuestion(
                    int chapterId, int questionId)
            throws RemoteException, RemoteBusinessException;

    int addVocabularyMatchingQuestion(
            int chapterId, String prompt,
            List<UC6MatchingPairDTO> pairs,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void editVocabularyMatchingQuestion(
            int chapterId, int questionId, String prompt,
            List<UC6MatchingPairDTO> pairs,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void deleteVocabularyMatchingQuestion(
            int chapterId, int questionId,
            boolean confirmed, String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-07: Sentence Completion Questions

    boolean isSentenceCompletionEnabled(int chapterId)
            throws RemoteException, RemoteBusinessException;

    List<UC7SentenceCompletionQuestionDTO>
            listSentenceCompletionQuestions(int chapterId)
            throws RemoteException, RemoteBusinessException;

    UC7SentenceCompletionQuestionDTO
            getSentenceCompletionQuestion(int questionId)
            throws RemoteException, RemoteBusinessException;

    int addSentenceCompletionQuestion(
            UC7SentenceCompletionQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void updateSentenceCompletionQuestion(
            UC7SentenceCompletionQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void deleteSentenceCompletionQuestion(
            int chapterId, int questionId,
            boolean confirmed, String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-08: Translation Questions

    boolean isTranslationEnabled(int chapterId)
            throws RemoteException, RemoteBusinessException;

    List<UC8TranslationQuestionDTO>
            listTranslationQuestions(int chapterId)
            throws RemoteException, RemoteBusinessException;

    UC8TranslationQuestionDTO getTranslationQuestion(
            int questionId)
            throws RemoteException, RemoteBusinessException;

    int addTranslationQuestion(
            UC8TranslationQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void updateTranslationQuestion(
            UC8TranslationQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void deleteTranslationQuestion(
            int chapterId, int questionId,
            boolean confirmed, String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-09: Persian Typing Questions

    boolean isPersianTypingEnabled(int chapterId)
            throws RemoteException, RemoteBusinessException;

    List<UC9PersianTypingQuestionDTO>
            listPersianTypingQuestions(int chapterId)
            throws RemoteException, RemoteBusinessException;

    UC9PersianTypingQuestionDTO getPersianTypingQuestion(
            int chapterId, int questionId)
            throws RemoteException, RemoteBusinessException;

    int addPersianTypingQuestion(
            UC9PersianTypingQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void updatePersianTypingQuestion(
            UC9PersianTypingQuestionDTO question,
            String expectedRevision)
            throws RemoteException, RemoteBusinessException;

    void deletePersianTypingQuestion(
            int chapterId, int questionId,
            boolean confirmed, String expectedRevision)
            throws RemoteException, RemoteBusinessException;


    // UC-10: Learner Chapter Reading

    UC10ChapterReadingDTO readChapter(int chapterId)
            throws RemoteException, RemoteBusinessException;


    // UC-11: Exercise Attempt
    // UC-12: Results and Corrective Feedback

    ExercisePresentationDTO startExercise(int chapterId)
            throws RemoteException, RemoteBusinessException;

    UC12ResultsDTO submitExercise(
            ExerciseSubmissionDTO submission)
            throws RemoteException, RemoteBusinessException;
}
