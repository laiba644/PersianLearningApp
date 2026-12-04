package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;

public final class ChapterDeleteRmiCheck {
    private ChapterDeleteRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Supply the ID printed by ChapterRenameProbe.");
        }

        int id = Integer.parseInt(args[0]);
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        String title = service.getChapter(id).getTitle();
        if (!title.startsWith("تبدیل شدہ آزمائشی باب ")) {
            throw new IllegalArgumentException("ID does not belong to the renamed test chapter.");
        }
        String current = service.getChapterRevision(id);
        if (Long.parseLong(current) <= 1) {
            throw new IllegalStateException("The test chapter must already have been renamed.");
        }

        service.deleteChapter(id, false, current);
        assertUnchanged(service, id, title, current);
        System.out.println("Cancelled delete left test chapter " + id + " unchanged.");

        try {
            service.deleteChapter(id, true, "1");
            throw new IllegalStateException("The server accepted a stale deletion.");
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.CONFLICT) {
                throw failure;
            }
        }
        assertUnchanged(service, id, title, current);
        System.out.println("Stale delete rejected as CONFLICT.");

        service.deleteChapter(id, true, current);
        try {
            service.getChapter(id);
            throw new IllegalStateException("The deleted test chapter is still readable.");
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.BUSINESS) {
                throw failure;
            }
        }
        System.out.println("Confirmed delete removed test chapter " + id + ".");
    }

    private static void assertUnchanged(RemoteBusinessFacade service, int id,
            String title, String revision) throws Exception {
        if (!title.equals(service.getChapter(id).getTitle())
                || !revision.equals(service.getChapterRevision(id))) {
            throw new IllegalStateException("The request changed the saved chapter.");
        }
    }
}
