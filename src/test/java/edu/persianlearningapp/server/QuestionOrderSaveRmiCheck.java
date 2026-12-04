package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.Arrays;
import java.util.List;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;

public final class QuestionOrderSaveRmiCheck {
    private QuestionOrderSaveRmiCheck() {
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

        List<Integer> original = service.getQuestionOrder(chapterId);
        String current = service.getChapterRevision(chapterId);
        String mismatched = "1".equals(current) ? "2" : "1";
        expect(RemoteFailureTypeEnum.CONFLICT,
                () -> service.saveQuestionOrder(chapterId, original, mismatched));
        System.out.println("Mismatched revision rejected as CONFLICT.");

        int questionId = original.isEmpty() ? 1 : original.get(0);
        expect(RemoteFailureTypeEnum.VALIDATION,
                () -> service.saveQuestionOrder(chapterId, Arrays.asList(questionId, questionId), current));
        System.out.println("Duplicate question IDs rejected.");

        if (!original.equals(service.getQuestionOrder(chapterId))
                || !current.equals(service.getChapterRevision(chapterId))) {
            throw new IllegalStateException("A rejected request changed the question order or revision.");
        }
        System.out.println("Question order and revision unchanged.");
    }

    private static void expect(RemoteFailureTypeEnum type, RemoteCall call) throws Exception {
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
