package edu.persianlearningapp.dao;

public interface DAOFactory {
    ChapterDAO createChapterDAO();
    ComponentDAO createComponentDAO();
    ComponentContentDAO createComponentContentDAO();
    GlossaryDAO createGlossaryDAO();
    IDALFacade createDALFacade();
    IExerciseConfigurationDAO createExerciseConfigurationDAO();
    IQuestionOrderDAO createQuestionOrderDAO();
    IUC5MultipleChoiceDAO createUC5MultipleChoiceDAO();
    IUC7SentenceCompletionDAO createUC7SentenceCompletionDAO();
}
