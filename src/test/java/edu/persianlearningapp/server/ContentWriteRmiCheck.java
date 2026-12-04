package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.Collections;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;

public final class ContentWriteRmiCheck {
    private ContentWriteRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        StringBuilder title = new StringBuilder("آزمائشی مواد ");
        for (char digit : Long.toString(System.currentTimeMillis()).toCharArray()) {
            title.append((char) ('\u06F0' + digit - '0'));
        }
        int id = service.createChapter(title.toString());
        System.out.println("Created test chapter ID: " + id);
        service.saveStructure(id, Collections.singletonList(
                new UC2ChapterComponentDTO(0, id, "LESSON_TEXT", 1)),
                service.getChapterRevision(id));
        int component = service.getStructure(id).get(0).getId();

        String persian = "امروز هوا خوب است";
        String urdu = "آج موسم اچھا ہے";
        String beforeSave = service.getChapterRevision(id);
        service.saveContent(id, component, persian, urdu, beforeSave);
        String afterSave = service.getChapterRevision(id);
        if (beforeSave.equals(afterSave)) {
            throw new IllegalStateException("Content save did not advance the revision.");
        }
        System.out.printf("Content saved. Revision %s -> %s%n", beforeSave, afterSave);

        expectConflict(() -> service.saveContent(id, component, "متن دیگر", "دوسرا متن", beforeSave));
        expectConflict(() -> service.removeContent(id, component, beforeSave));
        UC3ComponentContentDTO saved = service.getContent(id, component);
        if (saved == null || !persian.equals(saved.getPersianContent())
                || !urdu.equals(saved.getUrduContent())
                || !afterSave.equals(service.getChapterRevision(id))) {
            throw new IllegalStateException("A stale request changed the saved content or revision.");
        }
        System.out.println("Stale save and remove rejected; content and revision unchanged.");

        service.removeContent(id, component, afterSave);
        String afterRemove = service.getChapterRevision(id);
        if (afterSave.equals(afterRemove) || service.getContent(id, component) != null) {
            throw new IllegalStateException("Content removal did not clear the content and advance the revision.");
        }
        System.out.printf("Content removed. Revision %s -> %s%n", afterSave, afterRemove);

        service.deleteChapter(id, true, afterRemove);
        System.out.println("Test chapter removed.");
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
