package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;

public final class ExerciseSettingsSaveRmiCheck {
    private ExerciseSettingsSaveRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        StringBuilder title = new StringBuilder("آزمائشی مشق ");
        for (char digit : Long.toString(System.currentTimeMillis()).toCharArray()) {
            title.append((char) ('\u06F0' + digit - '0'));
        }
        int id = service.createChapter(title.toString());
        System.out.println("Created test chapter ID: " + id);
        String before = service.getChapterRevision(id);
        ExerciseConfigurationDTO settings = new ExerciseConfigurationDTO(id);
        settings.addExerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE);
        service.saveExerciseConfiguration(settings, before);
        String current = service.getChapterRevision(id);
        if (before.equals(current)) {
            throw new IllegalStateException("Settings save did not advance the revision.");
        }
        System.out.printf("Exercise settings saved. Revision %s -> %s%n", before, current);

        try {
            service.saveExerciseConfiguration(new ExerciseConfigurationDTO(id), before);
            throw new IllegalStateException("Stale settings save was accepted.");
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.CONFLICT) {
                throw failure;
            }
        }
        if (!service.getExerciseConfiguration(id).hasExerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE)
                || !current.equals(service.getChapterRevision(id))) {
            throw new IllegalStateException("Stale write changed the exercise settings or revision.");
        }
        System.out.println("Stale settings save rejected; settings and revision unchanged.");
        service.deleteChapter(id, true, current);
        System.out.println("Test chapter removed.");
    }
}
