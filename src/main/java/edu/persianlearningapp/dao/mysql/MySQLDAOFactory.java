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
        return new DALFacade(createChapterDAO(), createComponentDAO(), createComponentContentDAO(), createGlossaryDAO(),createExerciseConfigurationDAO(), createQuestionOrderDAO(),createUC5MultipleChoiceDAO());
    }
    public IExerciseConfigurationDAO createExerciseConfigurationDAO() {
        return new MySQLExerciseConfigurationDAO();
    }
    public IQuestionOrderDAO createQuestionOrderDAO() {
        return new MySQLQuestionOrderDAO();
    }
    public IUC5MultipleChoiceDAO createUC5MultipleChoiceDAO() {
        return new UC5MySQLMultipleChoiceDAO();
    }
}
