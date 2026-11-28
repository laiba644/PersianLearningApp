package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.AbstractDAOFactory;
import edu.persianlearningapp.dao.IUC1ChapterDAO;
import edu.persianlearningapp.dao.IUC3ComponentContentDAO;
import edu.persianlearningapp.dao.IUC2ComponentDAO;
import edu.persianlearningapp.dao.IUC4GlossaryDAO;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.IExerciseConfigurationDAO;
import edu.persianlearningapp.dao.IQuestionOrderDAO;
import edu.persianlearningapp.dao.IUC5MultipleChoiceDAO;
import edu.persianlearningapp.dao.IUC7SentenceCompletionDAO;
import edu.persianlearningapp.dao.IUC8TranslationDAO;
import edu.persianlearningapp.dao.IUC9PersianTypingDAO;
import edu.persianlearningapp.dao.IUC6VocabularyMatchingDAO;

public class MySQLDAOFactory extends AbstractDAOFactory {
    public IUC1ChapterDAO createChapterDAO() {
        return new UC1MySQLChapterDAO();
    }
    public IUC2ComponentDAO createComponentDAO() {
        return new UC2MySQLComponentDAO();
    }
    public IUC3ComponentContentDAO createComponentContentDAO() {
        return new UC3MySQLComponentContentDAO();
    }
    public IUC4GlossaryDAO createGlossaryDAO() {
        return new UC4MySQLGlossaryDAO();
    }
    public IDALFacade createDALFacade() {
        return new DALFacade(
                createChapterDAO(), createComponentDAO(), createComponentContentDAO(),
                createGlossaryDAO(), createExerciseConfigurationDAO(), createQuestionOrderDAO(),
                createUC5MultipleChoiceDAO(), createUC7SentenceCompletionDAO(),
                createUC8TranslationDAO(), createUC6VocabularyMatchingDAO(),
                createUC9PersianTypingDAO());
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
    public IUC9PersianTypingDAO createUC9PersianTypingDAO() {
        return new UC9MySQLPersianTypingDAO();
    }

    @Override
    public IUC6VocabularyMatchingDAO createUC6VocabularyMatchingDAO() {
        return new UC6MySQLVocabularyMatchingDAO();
    }
}
