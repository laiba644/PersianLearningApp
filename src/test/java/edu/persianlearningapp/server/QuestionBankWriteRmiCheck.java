package edu.persianlearningapp.server;

import java.rmi.registry.LocateRegistry;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

public final class QuestionBankWriteRmiCheck {
    private QuestionBankWriteRmiCheck() {}

    public static void main(String[] args) throws Exception {
        String blank = args.length == 0 ? "____" : args[0];
        String host = System.getProperty("persian.rmi.host", "127.0.0.1");
        int port = Integer.getInteger("persian.rmi.registryPort", 1099);
        String name = System.getProperty("persian.rmi.serviceName", "PersianLearning");
        RemoteBusinessFacade service = (RemoteBusinessFacade)
                LocateRegistry.getRegistry(host, port).lookup(name);
        verify(service, blank);
    }

    static void verify(RemoteBusinessFacade service, String blank) throws Exception {
        StringBuilder title = new StringBuilder("آزمائشی سوال بینک ");
        for (char digit : Long.toString(System.currentTimeMillis()).toCharArray()) {
            title.append((char) ('\u06F0' + digit - '0'));
        }
        int chapter = service.createChapter(title.toString());
        System.out.println("Created test chapter ID: " + chapter);

        try (AutoCloseable cleanup = () -> {
            service.deleteChapter(chapter, true, service.getChapterRevision(chapter));
            System.out.println("Test chapter removed.");
        }) {
            ExerciseConfigurationDTO config = new ExerciseConfigurationDTO(chapter);
            config.addExerciseType(ExerciseTypeEnum.VOCABULARY_MATCHING);
            config.addExerciseType(ExerciseTypeEnum.SENTENCE_COMPLETION);
            config.addExerciseType(ExerciseTypeEnum.TRANSLATION);
            config.addExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
            service.saveExerciseConfiguration(config, service.getChapterRevision(chapter));

            String before = service.getChapterRevision(chapter);
            expectFailure(RemoteFailureTypeEnum.BUSINESS, () -> service.addVocabularyMatchingQuestion(
                    chapter, "واژه‌ها", Collections.emptyList(), before));
            require(before.equals(service.getChapterRevision(chapter))
                    && service.listVocabularyMatchingQuestions(chapter).isEmpty(),
                    "Rejected vocabulary write changed the revision or question list.");
            System.out.println("Rejected vocabulary write left questions and revision unchanged.");

            List<UC6MatchingPairDTO> pairs = Arrays.asList(
                    new UC6MatchingPairDTO(0, "آب", "پانی", 1),
                    new UC6MatchingPairDTO(0, "نان", "روٹی", 2));
            check(service, chapter, "Vocabulary matching",
                    revision -> service.addVocabularyMatchingQuestion(chapter, "واژه‌ها", pairs, revision),
                    (id, revision) -> service.editVocabularyMatchingQuestion(
                            chapter, id, "معنی واژه‌ها", pairs, revision),
                    id -> service.getVocabularyMatchingQuestion(chapter, id).getPrompt(),
                    (id, confirm, revision) -> service.deleteVocabularyMatchingQuestion(
                            chapter, id, confirm, revision),
                    () -> service.listVocabularyMatchingQuestions(chapter).size(),
                    "واژه‌ها", "معنی واژه‌ها");

            String firstSentence = "من به " + blank + " رفتم";
            String editedSentence = "او به " + blank + " رفت";
            check(service, chapter, "Sentence completion",
                    revision -> service.addSentenceCompletionQuestion(
                            new UC7SentenceCompletionQuestionDTO(0, chapter, firstSentence, "مدرسه", 0),
                            revision),
                    (id, revision) -> service.updateSentenceCompletionQuestion(
                            new UC7SentenceCompletionQuestionDTO(id, chapter, editedSentence, "بازار",
                                    service.getSentenceCompletionQuestion(id).getDisplayOrder()), revision),
                    id -> service.getSentenceCompletionQuestion(id).getIncompleteSentence(),
                    (id, confirm, revision) -> service.deleteSentenceCompletionQuestion(
                            chapter, id, confirm, revision),
                    () -> service.listSentenceCompletionQuestions(chapter).size(),
                    firstSentence, editedSentence);

            check(service, chapter, "Translation",
                    revision -> service.addTranslationQuestion(
                            new UC8TranslationQuestionDTO(0, chapter, "من کتاب می‌خوانم", "میں کتاب پڑھتا ہوں", 0),
                            revision),
                    (id, revision) -> service.updateTranslationQuestion(
                            new UC8TranslationQuestionDTO(id, chapter, "من آب می‌نوشم", "میں پانی پیتا ہوں",
                                    service.getTranslationQuestion(id).getDisplayOrder()), revision),
                    id -> service.getTranslationQuestion(id).getSourceText(),
                    (id, confirm, revision) -> service.deleteTranslationQuestion(chapter, id, confirm, revision),
                    () -> service.listTranslationQuestions(chapter).size(), "من کتاب می‌خوانم", "من آب می‌نوشم");

            check(service, chapter, "Persian typing",
                    revision -> service.addPersianTypingQuestion(
                            new UC9PersianTypingQuestionDTO(0, chapter, "عبارت را بنویسید", "صبح بخیر", 0),
                            revision),
                    (id, revision) -> service.updatePersianTypingQuestion(
                            new UC9PersianTypingQuestionDTO(id, chapter, "جمله را بنویسید", "شب بخیر",
                                    service.getPersianTypingQuestion(chapter, id).getDisplayOrder()), revision),
                    id -> service.getPersianTypingQuestion(chapter, id).getPrompt(),
                    (id, confirm, revision) -> service.deletePersianTypingQuestion(chapter, id, confirm, revision),
                    () -> service.listPersianTypingQuestions(chapter).size(), "عبارت را بنویسید", "جمله را بنویسید");
        }
        System.out.println("UC-06 to UC-09 real RMI write checks passed.");
    }

    private static void check(RemoteBusinessFacade service, int chapter, String type,
            Add add, Edit edit, Read read, Delete delete, Count count, String original, String updated)
            throws Exception {
        String beforeAdd = service.getChapterRevision(chapter);
        int id = add.run(beforeAdd);
        String afterAdd = advanced(service, chapter, beforeAdd);
        require(id > 0 && count.get() == 1 && original.equals(read.get(id)), type + " add failed.");

        edit.run(id, afterAdd);
        String afterEdit = advanced(service, chapter, afterAdd);
        expectFailure(RemoteFailureTypeEnum.CONFLICT, () -> edit.run(id, afterAdd));
        delete.run(id, false, null);
        require(count.get() == 1 && updated.equals(read.get(id))
                && afterEdit.equals(service.getChapterRevision(chapter)),
                type + " edit, stale rejection, or cancelled delete failed.");

        delete.run(id, true, afterEdit);
        advanced(service, chapter, afterEdit);
        require(count.get() == 0, type + " confirmed delete failed.");
        System.out.println(type + ": add, edit, stale rejection, cancel and delete passed.");
    }

    private static String advanced(RemoteBusinessFacade service, int chapter, String previous)
            throws Exception {
        String current = service.getChapterRevision(chapter);
        require(Long.parseLong(current) == Long.parseLong(previous) + 1, "Revision did not advance once.");
        return current;
    }

    private static void expectFailure(RemoteFailureTypeEnum type, Call call) throws Exception {
        try {
            call.run();
        } catch (RemoteBusinessException failure) {
            if (failure.getFailureType() == type) {
                return;
            }
            throw failure;
        }
        throw new IllegalStateException("Expected " + type + ", but the server accepted the request.");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private interface Call { void run() throws Exception; }
    private interface Add { int run(String revision) throws Exception; }
    private interface Edit { void run(int id, String revision) throws Exception; }
    private interface Read { String get(int id) throws Exception; }
    private interface Delete { void run(int id, boolean confirm, String revision) throws Exception; }
    private interface Count { int get() throws Exception; }
}
