package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.AbstractDAOFactory;
import edu.persianlearningapp.dao.ChapterDAO;
import edu.persianlearningapp.dao.ComponentContentDAO;
import edu.persianlearningapp.dao.ComponentDAO;
import edu.persianlearningapp.dao.GlossaryDAO;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.IExerciseConfigurationDAO;
import edu.persianlearningapp.dao.IQuestionOrderDAO;
import edu.persianlearningapp.dao.IUC5MultipleChoiceDAO;
import edu.persianlearningapp.dao.IUC7SentenceCompletionDAO;
import edu.persianlearningapp.dao.IUC8TranslationDAO;
import edu.persianlearningapp.dao.IUC6VocabularyMatchingDAO;

public class MySQLDAOFactory extends AbstractDAOFactory {
    public ChapterDAO createChapterDAO() {
        return new MySQLChapterDAO();
    }
    public ComponentDAO createComponentDAO() {
        return new MySQLComponentDAO();
    }
    public ComponentContentDAO createComponentContentDAO() {
        return new MySQLComponentContentDAO();
    }
    public GlossaryDAO createGlossaryDAO() {
        return new MySQLGlossaryDAO();
    }
    public IDALFacade createDALFacade() {
        return new DALFacade(
                createChapterDAO(), createComponentDAO(), createComponentContentDAO(),
                createGlossaryDAO(), createExerciseConfigurationDAO(), createQuestionOrderDAO(),
                createUC5MultipleChoiceDAO(), createUC7SentenceCompletionDAO(),
                createUC8TranslationDAO(), createUC6VocabularyMatchingDAO());
    }
    public IExerciseConfigurationDAO createExerciseConfigurationDAO() {
        return new MySQLExerciseConfigurationDAO();
    }
    public IQuestionOrderDAO createQuestionOrderDAO() {
        return new MySQLQuestionOrderDAO();
    }
    @Override
    public IUC5MultipleChoiceDAO createUC5MultipleChoiceDAO() {
        return new UC5MySQLMultipleChoiceDAO();
    }

    @Override
    public IUC7SentenceCompletionDAO createUC7SentenceCompletionDAO() {
        return new UC7MySQLSentenceCompletionDAO();
    }

    @Override
    public IUC8TranslationDAO createUC8TranslationDAO() {
        return new UC8MySQLTranslationDAO();
    }

    @Override
    public IUC6VocabularyMatchingDAO createUC6VocabularyMatchingDAO() {
        return new UC6MySQLVocabularyMatchingDAO();
    }
}