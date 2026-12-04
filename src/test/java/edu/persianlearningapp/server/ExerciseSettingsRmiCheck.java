package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.List;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;

public final class ExerciseSettingsRmiCheck {
    private ExerciseSettingsRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Supply a chapter ID.");
        }

        int chapterId = Integer.parseInt(args[0]);
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);

        if (service.getExerciseConfiguration(chapterId) == null) {
            throw new IllegalStateException("No exercise configuration returned.");
        }
        System.out.printf("Exercise settings received for chapter %d.%n", chapterId);
        List<Integer> order = service.getQuestionOrder(chapterId);
        System.out.println("Question order received: " + order);

        expectValidation(() -> service.getExerciseConfiguration(0));
        expectValidation(() -> service.getQuestionOrder(0));
        System.out.println("Invalid chapter ID rejected by both settings reads.");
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
