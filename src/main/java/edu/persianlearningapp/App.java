package edu.persianlearningapp;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.business.BusinessFacade;
import edu.persianlearningapp.business.IUC1ChapterBO;
import edu.persianlearningapp.business.UC1ChapterBO;
import edu.persianlearningapp.business.IUC3ContentBO;
import edu.persianlearningapp.business.UC3ContentBO;
import edu.persianlearningapp.business.IExerciseConfigurationBO;
import edu.persianlearningapp.business.ExerciseConfigurationBO;
import edu.persianlearningapp.business.IUC4GlossaryBO;
import edu.persianlearningapp.business.UC4GlossaryBO;
import edu.persianlearningapp.business.IUC5MultipleChoiceBO;
import edu.persianlearningapp.business.IQuestionOrderBO;
import edu.persianlearningapp.business.QuestionOrderBO;
import edu.persianlearningapp.business.IUC2StructureBO;
import edu.persianlearningapp.business.UC2StructureBO;
import edu.persianlearningapp.business.UC5MultipleChoiceBO;
import edu.persianlearningapp.business.IUC6VocabularyMatchingBO;
import edu.persianlearningapp.business.UC6VocabularyMatchingBO;
import edu.persianlearningapp.business.IUC7SentenceCompletionBO;
import edu.persianlearningapp.business.UC7SentenceCompletionBO;
import edu.persianlearningapp.business.IUC8TranslationBO;
import edu.persianlearningapp.business.UC8TranslationBO;
import edu.persianlearningapp.dao.AbstractDAOFactory;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.mysql.MySQLDAOFactory;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.presentation.MainFrame;
public class App {
    public static void main(String[] args) {
        AbstractDAOFactory adf = new MySQLDAOFactory();
        IDALFacade dal = adf.createDALFacade();
        LearningEventSource events = new LearningEventSource();
        IUC1ChapterBO chapterBO = new UC1ChapterBO(dal, events);
        IUC2StructureBO structurebo = new UC2StructureBO(dal);
        IUC3ContentBO contentBO = new UC3ContentBO(dal);
        IUC4GlossaryBO glossaryBO = new UC4GlossaryBO(dal);
        IExerciseConfigurationBO exerciseConfigurationBO = new ExerciseConfigurationBO(dal);
        IQuestionOrderBO questionOrderBO = new QuestionOrderBO(dal);
        IUC5MultipleChoiceBO mcqBO = new UC5MultipleChoiceBO(dal, dal);
        IUC7SentenceCompletionBO sentenceCompletionBO = new UC7SentenceCompletionBO(dal);
        IUC8TranslationBO translationBO = new UC8TranslationBO(dal);
        IUC6VocabularyMatchingBO vocabularyMatchingBO = new UC6VocabularyMatchingBO(dal);
        BusinessFacade businessFacade = new BusinessFacade(
                chapterBO, structurebo, contentBO, glossaryBO,
                exerciseConfigurationBO, questionOrderBO, mcqBO, sentenceCompletionBO, translationBO,
                vocabularyMatchingBO);
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                javax.swing.UIManager.put("OptionPane.messageFont",javax.swing.UIManager.getFont("Label.font").deriveFont(22f));
                MainFrame frame = new MainFrame(businessFacade, events);
                frame.setVisible(true);
            }
        });
    }
}