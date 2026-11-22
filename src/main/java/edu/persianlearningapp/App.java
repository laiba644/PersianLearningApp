package edu.persianlearningapp;
import javax.swing.SwingUtilities;

import edu.persianlearningapp.business.BusinessFacade;
import edu.persianlearningapp.business.IBusinessFacade;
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
        IBusinessFacade businessFacade = new BusinessFacade(dal, events);
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                javax.swing.UIManager.put("OptionPane.messageFont",javax.swing.UIManager.getFont("Label.font").deriveFont(22f));
                MainFrame frame = new MainFrame(businessFacade, events);
                frame.setVisible(true);
            }
        });
    }
}