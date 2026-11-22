package edu.persianlearningapp.dao;

public interface DAOFactory {
    IUC1ChapterDAO createChapterDAO();
    IUC2ComponentDAO createComponentDAO();
    IUC3ComponentContentDAO createComponentContentDAO();
    IUC4GlossaryDAO createGlossaryDAO();
    IDALFacade createDALFacade();
    IExerciseConfigurationDAO createExerciseConfigurationDAO();
    IQuestionOrderDAO createQuestionOrderDAO();
    IUC6VocabularyMatchingDAO createUC6VocabularyMatchingDAO();
    IUC7SentenceCompletionDAO createUC7SentenceCompletionDAO();
    IUC8TranslationDAO createUC8TranslationDAO();
    IUC5MultipleChoiceDAO createUC5MultipleChoiceDAO();
}