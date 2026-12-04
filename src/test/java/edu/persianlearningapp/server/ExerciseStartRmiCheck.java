package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;

import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;

public final class ExerciseStartRmiCheck {
    private ExerciseStartRmiCheck() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Supply a chapter ID with a configured exercise.");
        }
        int chapterId = Integer.parseInt(args[0]);
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        ExercisePresentationDTO first = service.startExercise(chapterId);
        ExercisePresentationDTO second = service.startExercise(chapterId);
        checkPresentation(first, chapterId);
        checkPresentation(second, chapterId);
        if (first.getExerciseId().equals(second.getExerciseId())) {
            throw new IllegalStateException("Two starts returned the same exercise ID.");
        }
        try {
            service.startExercise(0);
            throw new IllegalStateException("The server accepted chapter ID 0.");
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.VALIDATION) {
                throw failure;
            }
        }
        System.out.println("RMI exercise start passed: two distinct attempts and invalid chapter rejected.");
    }

    private static void checkPresentation(ExercisePresentationDTO presentation, int chapterId) {
        if (presentation.getChapterId() != chapterId || presentation.getQuestions().isEmpty()
                || presentation.getExerciseId().trim().isEmpty()) {
            throw new IllegalStateException("The exercise presentation is incomplete.");
        }
    }
}
