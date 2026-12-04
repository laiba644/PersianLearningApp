package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.List;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

public final class McqReadRmiCheck {
    private McqReadRmiCheck() {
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

        List<UC5MultipleChoiceQuestionDTO> questions = service.listMCQs(chapterId);
        System.out.printf("MCQ list received for chapter %d: %d question(s)%n",
                chapterId, questions.size());
        if (questions.isEmpty()) {
            System.out.println("No MCQs saved for this chapter; single-question read not checked.");
        } else {
            int firstId = questions.get(0).getQuestionId();
            UC5MultipleChoiceQuestionDTO question = service.getMCQ(chapterId, firstId);
            if (question.getQuestionId() != firstId || question.getChapterId() != chapterId) {
                throw new IllegalStateException("The server returned a different question.");
            }
            System.out.println("MCQ details received for question ID " + firstId + ".");
        }

        try {
            service.getMCQ(chapterId, 0);
            throw new IllegalStateException("The server accepted question ID 0.");
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.VALIDATION) {
                throw failure;
            }
        }
        System.out.println("Invalid MCQ question ID rejected.");
    }
}
