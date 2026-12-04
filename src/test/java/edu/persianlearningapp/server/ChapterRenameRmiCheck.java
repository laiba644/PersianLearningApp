package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;

public final class ChapterRenameRmiCheck {
    public static void main(String[] args) throws Exception {
        Registry registry = LocateRegistry.getRegistry("127.0.0.1", 1099);
        RemoteBusinessFacade first =
                (RemoteBusinessFacade) registry.lookup("PersianLearning");
        RemoteBusinessFacade second =
                (RemoteBusinessFacade) registry.lookup("PersianLearning");

        StringBuilder suffix = new StringBuilder();
        for (char digit : Long.toString(System.currentTimeMillis()).toCharArray()) {
            suffix.append((char) ('\u06F0' + digit - '0'));
        }

        int id = first.createChapter("آزمائشی باب " + suffix);
        System.out.println("Created test chapter ID: " + id);

        String oldRevision = second.getChapterRevision(id);
        String savedTitle = "تبدیل شدہ آزمائشی باب " + suffix;
        first.renameChapter(id, savedTitle, oldRevision);
        String newRevision = first.getChapterRevision(id);
        if (oldRevision.equals(newRevision)) {
            throw new IllegalStateException("Revision did not advance.");
        }
        System.out.println("Rename saved. Revision " + oldRevision + " -> " + newRevision);

        try {
            second.renameChapter(id, "پرانی تبدیلی " + suffix, oldRevision);
            throw new IllegalStateException("The server accepted a stale revision.");
        } catch (RemoteBusinessException e) {
            if (e.getFailureType() != RemoteFailureTypeEnum.CONFLICT) {
                throw e;
            }
        }

        if (!savedTitle.equals(first.getChapter(id).getTitle())
                || !newRevision.equals(first.getChapterRevision(id))) {
            throw new IllegalStateException("The stale request changed the saved chapter.");
        }
        System.out.println("Stale rename rejected as CONFLICT. Saved title and revision unchanged.");
    }
}
