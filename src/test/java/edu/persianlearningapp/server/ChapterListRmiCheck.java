package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.List;

import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;

public final class ChapterListRmiCheck {
    private ChapterListRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");

        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);
        String version = service.getContractVersion();
        if (!ContractVersion.isCompatible(version)) {
            throw new IllegalStateException("Incompatible server version: " + version);
        }

        List<UC1ChapterDTO> chapters = service.listChapters();
        System.out.printf("RMI chapter list received: %d chapter(s), contract %s%n",
                chapters.size(), version);
        if (chapters.isEmpty()) {
            throw new IllegalStateException("Add a chapter before checking remote chapter reads.");
        }

        int chapterId = chapters.get(0).getId();
        UC1ChapterDTO chapter = service.getChapter(chapterId);
        UC10ChapterReadingDTO reading = service.readChapter(chapterId);
        if (chapter.getId() != chapterId || reading.getChapter().getId() != chapterId) {
            throw new IllegalStateException("The server returned a different chapter.");
        }
        System.out.printf("RMI chapter details and reading received for ID %d%n", chapterId);

        String revision = service.getChapterRevision(chapterId);
        if (revision == null || revision.trim().isEmpty()) {
            throw new IllegalStateException("The server returned an empty chapter revision.");
        }
        System.out.printf("RMI chapter revision received for ID %d: %s%n", chapterId, revision);

        expectValidation(() -> service.getChapter(0));
        expectValidation(() -> service.readChapter(0));
        System.out.println("Invalid chapter ID rejected by both methods.");
    }

    private static void expectValidation(RemoteCall call) throws Exception {
        try {
            call.run();
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.VALIDATION) {
                throw failure;
            }
            return;
        }
        throw new IllegalStateException("The server accepted chapter ID 0.");
    }

    private interface RemoteCall {
        void run() throws Exception;
    }
}