package edu.persianlearningapp.dao;

import edu.persianlearningapp.DTO.UC11PersianTypingReadDTO;
import edu.persianlearningapp.DTO.UC8TranslationQuestionDTO;
import java.util.List;

/** Unified DAO contract used by business objects, matching the course DAL Facade notes. */
public interface IDALFacade extends IUC1ChapterDAO, IUC2ComponentDAO,
IUC3ComponentContentDAO, IUC4GlossaryDAO, IExerciseConfigurationDAO,
IQuestionOrderDAO, IUC5MultipleChoiceDAO, IUC7SentenceCompletionDAO,
IUC6VocabularyMatchingDAO {

List<UC8TranslationQuestionDTO> findTranslationsByChapterId(int chapterId);
UC8TranslationQuestionDTO findTranslationById(int questionId);
int insertTranslation(UC8TranslationQuestionDTO question);
boolean updateTranslation(UC8TranslationQuestionDTO question);
boolean deleteTranslation(int chapterId, int questionId);
default List<UC11PersianTypingReadDTO> findPersianTypingByChapterId(int chapterId) {

throw new DataAccessException(
    "Persian typing DAO integration is not available.", 
    null);
}
}