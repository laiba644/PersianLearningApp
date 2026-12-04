package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.List;
import java.util.function.ToIntFunction;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;

public final class QuestionBankReadRmiCheck {
    private QuestionBankReadRmiCheck() {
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

        check("Vocabulary matching", chapterId, service.listVocabularyMatchingQuestions(chapterId),
                q -> q.getQuestionId(), q -> q.getChapterId(),
                id -> service.getVocabularyMatchingQuestion(chapterId, id));
        System.out.println("Sentence completion enabled: " + service.isSentenceCompletionEnabled(chapterId));
        check("Sentence completion", chapterId, service.listSentenceCompletionQuestions(chapterId),
                q -> q.getQuestionId(), q -> q.getChapterId(), service::getSentenceCompletionQuestion);
        System.out.println("Translation enabled: " + service.isTranslationEnabled(chapterId));
        check("Translation", chapterId, service.listTranslationQuestions(chapterId),
                q -> q.getQuestionId(), q -> q.getChapterId(), service::getTranslationQuestion);
        System.out.println("Persian typing enabled: " + service.isPersianTypingEnabled(chapterId));
        check("Persian typing", chapterId, service.listPersianTypingQuestions(chapterId),
                q -> q.getQuestionId(), q -> q.getChapterId(),
                id -> service.getPersianTypingQuestion(chapterId, id));

        expectInvalid(() -> service.getVocabularyMatchingQuestion(chapterId, 0));
        expectInvalid(() -> service.getSentenceCompletionQuestion(0));
        expectInvalid(() -> service.getTranslationQuestion(0));
        expectInvalid(() -> service.getPersianTypingQuestion(chapterId, 0));
        System.out.println("Invalid question IDs rejected for all four types.");
    }

    private static <T> void check(String name, int chapter, List<T> questions,
            ToIntFunction<T> questionId, ToIntFunction<T> chapterId, ReadQuestion<T> read)
            throws Exception {
        System.out.printf("%s: %d question(s)%n", name, questions.size());
        if (questions.isEmpty()) {
            System.out.println("No saved questions; details check skipped for this type.");
            return;
        }
        int id = questionId.applyAsInt(questions.get(0));
        T question = read.get(id);
        if (question == null || questionId.applyAsInt(question) != id
                || chapterId.applyAsInt(question) != chapter) {
            throw new IllegalStateException("The server returned a different question for " + name);
        }
        System.out.println("Details received for question ID " + id + ".");
    }

    private static void expectInvalid(RemoteCall call) throws Exception {
        try {
            call.run();
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() != RemoteFailureTypeEnum.VALIDATION) {
                throw failure;
            }
            return;
        }
        throw new IllegalStateException("The server accepted question ID 0.");
    }

    private interface ReadQuestion<T> {
        T get(int id) throws Exception;
    }

    private interface RemoteCall {
        void run() throws Exception;
    }
}
