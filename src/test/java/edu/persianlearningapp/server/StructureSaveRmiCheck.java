package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;

public final class StructureSaveRmiCheck {
    private StructureSaveRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        StringBuilder title = new StringBuilder("آزمائشی ساخت ");
        for (char digit : Long.toString(System.currentTimeMillis()).toCharArray()) {
            title.append((char) ('\u06F0' + digit - '0'));
        }
        int id = service.createChapter(title.toString());
        System.out.println("Created test chapter ID: " + id);
        String initial = service.getChapterRevision(id);
        UC2ChapterComponentDTO component = new UC2ChapterComponentDTO(0, id, "LESSON_TEXT", 1);
        service.saveStructure(id, Collections.singletonList(component), initial);
        String current = service.getChapterRevision(id);
        if (initial.equals(current)) {
            throw new IllegalStateException("Saving structure did not advance the revision.");
        }
        assertStructure(service, id, current);
        System.out.printf("Structure saved. Revision %s -> %s%n", initial, current);

        expectFailure(RemoteFailureTypeEnum.CONFLICT,
                () -> service.saveStructure(id, Collections.emptyList(), initial));
        assertStructure(service, id, current);
        System.out.println("Stale structure save rejected as CONFLICT.");

        expectFailure(RemoteFailureTypeEnum.BUSINESS,
                () -> service.saveStructure(id, Arrays.asList(component, component), current));
        assertStructure(service, id, current);
        System.out.println("Invalid structure rejected; contents and revision unchanged.");

        service.deleteChapter(id, true, current);
        System.out.println("Test chapter removed.");
    }

    private static void assertStructure(RemoteBusinessFacade service, int id, String revision)
            throws Exception {
        List<UC2ChapterComponentDTO> stored = service.getStructure(id);
        if (stored.size() != 1 || !"LESSON_TEXT".equals(stored.get(0).getComponentType())
                || stored.get(0).getDisplayOrder() != 1
                || !revision.equals(service.getChapterRevision(id))) {
            throw new IllegalStateException("Unexpected chapter structure or revision.");
        }
    }

    private static void expectFailure(RemoteFailureTypeEnum type, RemoteCall call) throws Exception {
        try {
            call.run();
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != type) {
                throw failure;
            }
            return;
        }
        throw new IllegalStateException("Expected failure: " + type);
    }

    private interface RemoteCall {
        void run() throws Exception;
    }
}
