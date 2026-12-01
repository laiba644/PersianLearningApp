package edu.persianlearningapp.business;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

import java.util.Collections;
import java.util.List;
public class StubDALFacade implements IDALFacade {
    // UC-01
    public int insert(UC1ChapterDTO chapter) { return 1; }
    public List<UC1ChapterDTO> findAll() { return Collections.<UC1ChapterDTO>emptyList(); }
    public UC1ChapterDTO findById(int chapterId) { return null; }
    public boolean updateTitle(int chapterId, String title) { return false; }
    public boolean deleteById(int chapterId) { return false; }

    @Override
    public boolean existsByTitleExceptId(String title, int excludedChapterId) {
        return false;
    }

    // UC-02
    public List<UC2ChapterComponentDTO> findComponentsByChapterId(int chapterId) {
        return Collections.<UC2ChapterComponentDTO>emptyList();
    }
    public void replaceStructure(int chapterId, List<UC2ChapterComponentDTO> components) {
    }

    // UC-03
    public UC3ComponentContentDTO findContent(int chapterId, int componentId) {
        return null;
    }
    public boolean saveContent(int chapterId, int componentId, String persian, String urdu) {
        return false;
    }
    public boolean deleteContent(int chapterId, int componentId) {
        return false;
    }

    // UC-04
    public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int chapterId) {
        return Collections.<UC4GlossaryEntryDTO>emptyList();
    }
    public int insert(UC4GlossaryEntryDTO entry) { return 1; }
    public boolean update(UC4GlossaryEntryDTO entry) { return false; }
    public boolean delete(int chapterId, int entryId) { return false; }

    // Shared exercise configuration and question ordering
    @Override
    public ExerciseConfigurationDTO findExerciseConfiguration(int chapterId) {
        return new ExerciseConfigurationDTO(chapterId);
    }
    @Override
    public void saveExerciseConfiguration(ExerciseConfigurationDTO configuration) {
    }
    @Override
    public List<Integer> findQuestionIdsInOrder(int chapterId) {
        return Collections.<Integer>emptyList();
    }
    @Override
    public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
    }

    // UC-06 vocabulary matching
    @Override
    public List<UC6VocabularyMatchingQuestionDTO> findVocabularyMatchingByChapterId(int chapterId) {
        return Collections.<UC6VocabularyMatchingQuestionDTO>emptyList();
    }
    @Override
    public UC6VocabularyMatchingQuestionDTO findVocabularyMatchingById(int chapterId, int questionId) {
        return null;
    }
    @Override
    public int insertVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
        return 1;
    }
    @Override
    public boolean updateVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
        return false;
    }
    @Override
    public boolean deleteVocabularyMatching(int chapterId, int questionId) {
        return false;
    }

    @Override
    public int insertQuestion(UC5MultipleChoiceQuestionDTO question) {
        throw new UnsupportedOperationException("MCQ insert must be defined by the test.");
    }

    @Override
    public List<UC5MultipleChoiceQuestionDTO> findQuestionsByChapterId(int chapterId) {
        return Collections.emptyList();
    }

    @Override
    public UC5MultipleChoiceQuestionDTO findQuestionById(int chapterId, int questionId) {
        return null;
    }

    @Override
    public boolean updateQuestion(UC5MultipleChoiceQuestionDTO question) {
        throw new UnsupportedOperationException("MCQ update must be defined by the test.");
    }

    @Override
    public boolean deleteQuestion(int chapterId, int questionId) {
        throw new UnsupportedOperationException("MCQ delete must be defined by the test.");
    }

    @Override
    public List<UC7SentenceCompletionQuestionDTO> findByChapterId(int chapterId) {
        return Collections.emptyList();
    }

    @Override
    public UC7SentenceCompletionQuestionDTO findSentenceCompletionById(int questionId) {
        return null;
    }

    @Override
    public int insert(UC7SentenceCompletionQuestionDTO question) {
        return 1;
    }

    @Override
    public boolean update(UC7SentenceCompletionQuestionDTO question) {
        return false;
    }

    @Override
    public boolean deleteSentenceCompletion(int chapterId, int questionId) {
        return false;
    }

    @Override
    public List<UC8TranslationQuestionDTO> findTranslationsByChapterId(int chapterId) {
        return Collections.emptyList();
    }

    @Override
    public UC8TranslationQuestionDTO findTranslationById(int questionId) {
        return null;
    }

    @Override
    public int insertTranslation(UC8TranslationQuestionDTO question) {
        return 0;
    }

    @Override
    public boolean updateTranslation(UC8TranslationQuestionDTO question) {
        return false;
    }

    @Override
    public boolean deleteTranslation(int chapterId, int questionId) {
        return false;
    }
}