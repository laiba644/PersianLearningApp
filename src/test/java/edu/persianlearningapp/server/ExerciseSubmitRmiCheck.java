package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionPresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;

public final class ExerciseSubmitRmiCheck {
    private ExerciseSubmitRmiCheck() {}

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

        ExercisePresentationDTO presentation = service.startExercise(chapterId);
        ExerciseSubmissionDTO incomplete = new ExerciseSubmissionDTO(
                presentation.getExerciseId(), chapterId, true, Collections.emptyList());
        try {
            service.submitExercise(incomplete);
            throw new IllegalStateException("The server accepted missing response records.");
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.VALIDATION) {
                throw failure;
            }
        }

        List<ExerciseQuestionSubmissionDTO> responses = new ArrayList<>();
        for (ExerciseQuestionPresentationDTO question : presentation.getQuestions()) {
            responses.add(ExerciseQuestionSubmissionDTO.unanswered(question.getQuestionId()));
        }
        ExerciseSubmissionDTO corrected = new ExerciseSubmissionDTO(
                presentation.getExerciseId(), chapterId, true, responses);

        ExecutorService clients = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Boolean> first = clients.submit(() -> {
                start.await();
                return submit(service, corrected);
            });
            Future<Boolean> second = clients.submit(() -> {
                start.await();
                return submit(service, corrected);
            });
            start.countDown();
            if (first.get(30, TimeUnit.SECONDS).equals(second.get(30, TimeUnit.SECONDS))) {
                throw new IllegalStateException("Expected one result and one duplicate rejection.");
            }
        } finally {
            clients.shutdownNow();
        }
        System.out.println("RMI exercise submit passed: invalid input rejected, one result returned, duplicate blocked.");
    }

    private static boolean submit(RemoteBusinessFacade service, ExerciseSubmissionDTO submission)
            throws Exception {
        try {
            if (service.submitExercise(submission) == null) {
                throw new IllegalStateException("The accepted exercise did not return a result.");
            }
            return true;
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.CONFLICT) {
                throw failure;
            }
            return false;
        }
    }
}
