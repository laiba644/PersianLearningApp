package edu.persianlearningapp.server;

import java.rmi.NoSuchObjectException;
import java.rmi.Remote;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import edu.persianlearningapp.business.BusinessFacade;
import edu.persianlearningapp.business.ExerciseDTOMapper;
import edu.persianlearningapp.business.UC1ChapterBO;
import edu.persianlearningapp.business.UC12ResultsBO;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.mysql.DatabaseConnection;
import edu.persianlearningapp.dao.mysql.MySQLChapterRevisionDAO;
import edu.persianlearningapp.dao.mysql.MySQLDAOFactory;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.server.business.ExerciseSessionRegistry;

public final class BusinessServer {
    private static final Logger LOGGER = Logger.getLogger(BusinessServer.class.getName());

    private BusinessServer() {
    }

    public static void main(String[] args) throws Exception {
        String host = requiredProperty("java.rmi.server.hostname", "127.0.0.1");
        int registryPort = readPort("persian.rmi.registryPort", "1099");
        int servicePort = readPort("persian.rmi.servicePort", "1100");
        String serviceName = requiredProperty("persian.rmi.serviceName", "PersianLearning");
        System.setProperty("java.rmi.server.hostname", host);

        IDALFacade dal = new MySQLDAOFactory().createDALFacade();
        LearningEventSource events = new LearningEventSource();
        MySQLChapterRevisionDAO revisions = new MySQLChapterRevisionDAO();
        UC1ChapterBO chapterBO = new UC1ChapterBO(dal, events);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(
                new BusinessFacade(dal, events), revisions::findRevision,
                (chapterId, title, revision) -> chapterBO.renameChapterIfCurrent(chapterId,
                        title, cleanTitle -> revisions.renameIfCurrent(chapterId, cleanTitle, revision)),
                (chapterId, revision) -> chapterBO.deleteChapterIfCurrent(chapterId,
                        () -> revisions.deleteIfCurrent(chapterId, revision)),
                revisions::writeIfCurrent, new ExerciseDTOMapper(), new ExerciseSessionRegistry(),
                new UC12ResultsBO());
        Registry registry = LocateRegistry.createRegistry(registryPort);
        try {
            Remote stub = UnicastRemoteObject.exportObject(service, servicePort);
            registry.bind(serviceName, stub);
            Runtime.getRuntime().addShutdownHook(new Thread(
                    () -> stop(service, registry), "persian-rmi-shutdown"));
        } catch (Exception failure) {
            stop(service, registry);
            throw failure;
        }

        System.out.printf("RMI ready: %s:%d/%s (service port %d)%n",
                host, registryPort, serviceName, servicePort);
    }

    private static String requiredProperty(String name, String fallback) {
        String value = System.getProperty(name, fallback).trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank.");
        }
        return value;
    }

    private static int readPort(String name, String fallback) {
        int port;
        try {
            port = Integer.parseInt(requiredProperty(name, fallback));
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException(name + " must be a valid TCP port.", failure);
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(name + " must be between 1 and 65535.");
        }
        return port;
    }

    private static void stop(Remote service, Registry registry) {
        unexport(service);
        unexport(registry);
        try {
            DatabaseConnection.close();
            System.out.println("RMI shutdown and JDBC cleanup complete.");
        } catch (SQLException failure) {
            LOGGER.log(Level.WARNING, "Could not close the JDBC connection during RMI shutdown.", failure);
        }
    }

    private static void unexport(Remote remote) {
        try {
            UnicastRemoteObject.unexportObject(remote, true);
        } catch (NoSuchObjectException ignored) {
            // The object had not been exported or was already stopped.
        }
    }
}
