package edu.persianlearningapp.dao;

import edu.persianlearningapp.DTO.UC8TranslationQuestionDTO;
import java.util.List;

/** Unified DAO contract used by business objects, matching the course DAL Facade notes. */
public interface IDALFacade extends ChapterDAO, ComponentDAO,
        ComponentContentDAO, GlossaryDAO, IExerciseConfigurationDAO,
        IQuestionOrderDAO, IUC5MultipleChoiceDAO, IUC7SentenceCompletionDAO {

    List<UC8TranslationQuestionDTO> findTranslationsByChapterId(int chapterId);
    UC8TranslationQuestionDTO findTranslationById(int questionId);
    int insertTranslation(UC8TranslationQuestionDTO question);
    boolean updateTranslation(UC8TranslationQuestionDTO question);
    boolean deleteTranslation(int chapterId, int questionId);
}