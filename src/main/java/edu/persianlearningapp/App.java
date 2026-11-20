package edu.persianlearningapp;
import edu.persianlearningapp.business.IUC5MultipleChoiceBO;
import edu.persianlearningapp.business.UC5MultipleChoiceBO;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.business.BusinessFacade;
import edu.persianlearningapp.business.ChapterBO;
import edu.persianlearningapp.business.ContentBO;
import edu.persianlearningapp.business.GlossaryBO;
import edu.persianlearningapp.business.StructureBO;
import edu.persianlearningapp.dao.AbstractDAOFactory;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.mysql.MySQLDAOFactory;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.presentation.MainFrame;
import edu.persianlearningapp.business.ExerciseConfigurationBO;
import edu.persianlearningapp.business.QuestionOrderBO;
public class App {
    public static void main(String[] args) {
    	AbstractDAOFactory adf = new MySQLDAOFactory();
        IDALFacade dal = adf.createDALFacade();
        LearningEventSource events = new LearningEventSource();
        ChapterBO chapterBO = new ChapterBO(dal, events);
        StructureBO structurebo = new StructureBO(dal);
        ContentBO contentBO = new ContentBO(dal);
        GlossaryBO glossaryBO = new GlossaryBO(dal);
        ExerciseConfigurationBO exerciseConfigurationBO =new ExerciseConfigurationBO(dal);
        QuestionOrderBO questionOrderBO = new QuestionOrderBO(dal);
        IUC5MultipleChoiceBO mcqBO = new UC5MultipleChoiceBO(dal, dal);
        BusinessFacade businessFacade = new BusinessFacade(chapterBO, structurebo, contentBO, glossaryBO, exerciseConfigurationBO, questionOrderBO, mcqBO);
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                MainFrame frame = new MainFrame(businessFacade, events);
                frame.setVisible(true);
            }
        });
    }
}