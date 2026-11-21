package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.dao.*;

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
        return new DALFacade(createChapterDAO(), createComponentDAO(), createComponentContentDAO(),
                createGlossaryDAO(), createExerciseConfigurationDAO(), createQuestionOrderDAO(),
                createUC7SentenceCompletionDAO(), createUC8TranslationDAO());
    }
    public IExerciseConfigurationDAO createExerciseConfigurationDAO() {
        return new MySQLExerciseConfigurationDAO();
    }
    public IQuestionOrderDAO createQuestionOrderDAO() {
        return new MySQLQuestionOrderDAO();
    }
    @Override
    public UC7SentenceCompletionDAO createUC7SentenceCompletionDAO() {
        return new UC7MySQLSentenceCompletionDAO();
    }

    @Override
    public IUC8TranslationDAO createUC8TranslationDAO() {
        return new UC8MySQLTranslationDAO();
    }
}
