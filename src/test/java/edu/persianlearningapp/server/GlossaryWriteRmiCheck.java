package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.List;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

public final class GlossaryWriteRmiCheck {
    private GlossaryWriteRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        StringBuilder title = new StringBuilder("آزمائشی لغت ");
        for (char digit : Long.toString(System.currentTimeMillis()).toCharArray()) {
            title.append((char) ('\u06F0' + digit - '0'));
        }

        int chapterId = service.createChapter(title.toString());
        System.out.println("Created test chapter ID: " + chapterId);
        String original = service.getChapterRevision(chapterId);
        int entryId = service.addEntry(chapterId, "آب", "پانی", original);
        String added = changedRevision(service, chapterId, original);
        expectEntry(service, chapterId, entryId, "پانی");
        System.out.printf("Glossary entry %d added. Revision %s -> %s%n", entryId, original, added);

        service.editEntry(chapterId, entryId, "آب", "صاف پانی", added);
        String edited = changedRevision(service, chapterId, added);
        expectConflict(() -> service.editEntry(chapterId, entryId, "آب", "دوسرا مطلب", added));
        expectConflict(() -> service.deleteEntry(chapterId, entryId, true, added));
        service.deleteEntry(chapterId, entryId, false, null);
        expectEntry(service, chapterId, entryId, "صاف پانی");
        if (!edited.equals(service.getChapterRevision(chapterId))) {
            throw new IllegalStateException("A rejected or cancelled write changed the revision.");
        }
        System.out.println("Stale edit and delete rejected; cancelled delete made no changes.");

        service.deleteEntry(chapterId, entryId, true, edited);
        String removed = changedRevision(service, chapterId, edited);
        if (!service.listForAdmin(chapterId).isEmpty()) {
            throw new IllegalStateException("The glossary entry is still present.");
        }
        System.out.printf("Glossary entry removed. Revision %s -> %s%n", edited, removed);
        service.deleteChapter(chapterId, true, removed);
        System.out.println("Test chapter removed.");
    }

    private static String changedRevision(RemoteBusinessFacade service, int chapterId,
            String before) throws Exception {
        String after = service.getChapterRevision(chapterId);
        if (before.equals(after)) {
            throw new IllegalStateException("The write did not advance the revision.");
        }
        return after;
    }

    private static void expectEntry(RemoteBusinessFacade service, int chapterId, int id,
            String meaning) throws Exception {
        List<UC4GlossaryEntryDTO> entries = service.listForAdmin(chapterId);
        if (entries.size() != 1 || entries.get(0).getId() != id
                || !"آب".equals(entries.get(0).getPersianWord())
                || !meaning.equals(entries.get(0).getUrduMeaning())) {
            throw new IllegalStateException("Unexpected glossary entry ID, word, or meaning.");
        }
    }

    private static void expectConflict(RemoteCall call) throws Exception {
        try {
            call.run();
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.CONFLICT) {
                throw failure;
            }
            return;
        }
        throw new IllegalStateException("Expected a stale revision conflict.");
    }

    private interface RemoteCall {
        void run() throws Exception;
    }
}
