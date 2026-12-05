package edu.persianlearningapp.server;

import java.rmi.AlreadyBoundException;
import java.rmi.NoSuchObjectException;
import java.rmi.Remote;
import java.rmi.RemoteException;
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

    public static void main(String[] args) {
        try {
            start(ServerConfig.load(args));
        } catch (IllegalArgumentException failure) {
            System.err.println("Server configuration error: " + failure.getMessage());
            System.exit(1);
        } catch (SQLException failure) {
            System.err.println("Could not connect to MySQL. Check that MySQL is running and verify "
                    + "db.url, db.user, and db.password. SQL state: " + failure.getSQLState());
            System.exit(1);
        } catch (RemoteException | AlreadyBoundException failure) {
            System.err.println("Could not start RMI (" + failure.getClass().getSimpleName()
                    + "). Check that the configured registry and service ports are available.");
            System.exit(1);
        }
    }

    private static void start(ServerConfig config) throws SQLException, RemoteException, AlreadyBoundException {
        System.setProperty("java.rmi.server.hostname", config.host);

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
        if (config.databaseUrl != null) {
            DatabaseConnection.configure(config.databaseUrl, config.databaseUser, config.databasePassword);
            DatabaseConnection.open();
        }

        Registry registry = null;
        try {
            registry = LocateRegistry.createRegistry(config.registryPort);
            Remote stub = UnicastRemoteObject.exportObject(service, config.servicePort);
            registry.bind(config.serviceName, stub);
            Registry boundRegistry = registry;
            Runtime.getRuntime().addShutdownHook(new Thread(
                    () -> stop(service, boundRegistry), "persian-rmi-shutdown"));
        } catch (RemoteException | AlreadyBoundException | RuntimeException failure) {
            stop(service, registry);
            throw failure;
        }

        System.out.printf("RMI ready: %s:%d/%s (service port %d)%n",
                config.host, config.registryPort, config.serviceName, config.servicePort);
    }

    private static void stop(Remote service, Registry registry) {
        unexport(service);
        if (registry != null) {
            unexport(registry);
        }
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
