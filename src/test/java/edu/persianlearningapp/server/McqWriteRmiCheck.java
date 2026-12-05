package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.Arrays;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC5AnswerOptionDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;

public final class McqWriteRmiCheck {
    private McqWriteRmiCheck() {
    }

    public static void main(String[] args) throws Exception {
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);
        verify(service);
    }

    static void verify(RemoteBusinessFacade service) throws Exception {
        StringBuilder title = new StringBuilder("آزمائشی سوالات ");
        for (char digit : Long.toString(System.currentTimeMillis()).toCharArray()) {
            title.append((char) ('\u06F0' + digit - '0'));
        }
        int chapterId = service.createChapter(title.toString());
        System.out.println("Created test chapter ID: " + chapterId);
        try (AutoCloseable cleanup = () -> service.deleteChapter(chapterId, true,
                service.getChapterRevision(chapterId))) {
            verifyQuestionBank(service, chapterId);
        }
        System.out.println("Test chapter removed.");
    }

    private static void verifyQuestionBank(RemoteBusinessFacade service, int chapterId) throws Exception {
        ExerciseConfigurationDTO config = new ExerciseConfigurationDTO(chapterId);
        config.addExerciseType(ExerciseTypeEnum.MULTIPLE_CHOICE);
        service.saveExerciseConfiguration(config, service.getChapterRevision(chapterId));

        int first = service.createMCQ(question(chapterId, "پہلا آزمائشی سوال"),
                service.getChapterRevision(chapterId));
        int second = service.createMCQ(question(chapterId, "دوسرا آزمائشی سوال"),
                service.getChapterRevision(chapterId));
        UC5MultipleChoiceQuestionDTO stored = service.getMCQ(chapterId, first);
        if (stored.getOptions().size() != 2
                || !Arrays.asList(first, second).equals(service.getQuestionOrder(chapterId))) {
            throw new IllegalStateException("Created MCQ options or initial question order do not match.");
        }
        System.out.println("Two MCQs created; answer options saved.");

        UC5MultipleChoiceQuestionDTO edited = new UC5MultipleChoiceQuestionDTO.Builder()
                .questionId(first).chapterId(chapterId).displayOrder(stored.getDisplayOrder())
                .prompt("تبدیل شدہ سوال").build();
        for (UC5AnswerOptionDTO option : stored.getOptions()) {
            edited.addOption(option);
        }
        String beforeEdit = service.getChapterRevision(chapterId);
        service.updateMCQ(edited, beforeEdit);
        String afterEdit = changedRevision(service, chapterId, beforeEdit);
        expectConflict(() -> service.updateMCQ(stored, beforeEdit));
        if (!"تبدیل شدہ سوال".equals(service.getMCQ(chapterId, first).getPrompt())
                || !afterEdit.equals(service.getChapterRevision(chapterId))) {
            throw new IllegalStateException("A stale update changed the saved MCQ.");
        }
        System.out.println("MCQ updated; stale update rejected.");

        service.saveQuestionOrder(chapterId, Arrays.asList(second, first), afterEdit);
        String afterReorder = changedRevision(service, chapterId, afterEdit);
        if (!Arrays.asList(second, first).equals(service.getQuestionOrder(chapterId))) {
            throw new IllegalStateException("The new question order was not saved.");
        }
        System.out.println("Question order reversed over RMI.");

        service.deleteMCQ(chapterId, first, false, null);
        if (!afterReorder.equals(service.getChapterRevision(chapterId))
                || service.listMCQs(chapterId).size() != 2) {
            throw new IllegalStateException("Cancelled deletion changed the chapter.");
        }
        service.deleteMCQ(chapterId, first, true, afterReorder);
        String afterDelete = changedRevision(service, chapterId, afterReorder);
        if (!Arrays.asList(second).equals(service.getQuestionOrder(chapterId))) {
            throw new IllegalStateException("The deleted MCQ still appears in the question order.");
        }
        System.out.println("Cancelled delete made no changes; confirmed delete removed the MCQ.");
    }

    private static UC5MultipleChoiceQuestionDTO question(int chapterId, String prompt) {
        UC5MultipleChoiceQuestionDTO question = new UC5MultipleChoiceQuestionDTO.Builder()
                .chapterId(chapterId).prompt(prompt).build();
        question.addOption(new UC5AnswerOptionDTO((short) 0, "بله", (short) 1, true));
        question.addOption(new UC5AnswerOptionDTO((short) 0, "نه", (short) 2, false));
        return question;
    }

    private static String changedRevision(RemoteBusinessFacade service, int chapterId, String before)
            throws Exception {
        String after = service.getChapterRevision(chapterId);
        if (before.equals(after)) {
            throw new IllegalStateException("The write did not advance the revision.");
        }
        return after;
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
