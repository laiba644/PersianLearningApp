package edu.persianlearningapp.dao;

public interface DAOFactory {
    ChapterDAO createChapterDAO();
    ComponentDAO createComponentDAO();
    ComponentContentDAO createComponentContentDAO();
    GlossaryDAO createGlossaryDAO();
    IDALFacade createDALFacade();
    IExerciseConfigurationDAO createExerciseConfigurationDAO();
    IQuestionOrderDAO createQuestionOrderDAO();
    IUC6VocabularyMatchingDAO createUC6VocabularyMatchingDAO();
    IUC7SentenceCompletionDAO createUC7SentenceCompletionDAO();
    IUC8TranslationDAO createUC8TranslationDAO();
    IUC5MultipleChoiceDAO createUC5MultipleChoiceDAO();
}