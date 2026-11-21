package edu.persianlearningapp.dao;

public interface DAOFactory {
    ChapterDAO createChapterDAO();
    ComponentDAO createComponentDAO();
    ComponentContentDAO createComponentContentDAO();
    GlossaryDAO createGlossaryDAO();
    IDALFacade createDALFacade();
    IExerciseConfigurationDAO createExerciseConfigurationDAO();
    IQuestionOrderDAO createQuestionOrderDAO();
    UC6VocabularyMatchingDAO createUC6VocabularyMatchingDAO();
}
