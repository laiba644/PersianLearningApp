package edu.persianlearningapp.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.rmi.ConnectException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.ServerException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC12ResultsDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

class BusinessFacadeRmiClientTest {

    @Test
    void cachesRevisionOnReadAndSendsItOnWriteWithoutRefetching() {
        RemoteStub stub = new RemoteStub();
        stub.revision = "rev-10";
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        UC1ChapterDTO chapter = client.getChapter(5);
        assertEquals(5, chapter.getId());
        assertEquals(1, stub.revisionReadCount);

        client.renameChapter(5, "نیا عنوان");
        assertEquals("rev-10", stub.lastExpectedRevision);
        assertEquals(1, stub.revisionReadCount);

        RemoteAccessException staleError = assertThrows(
                RemoteAccessException.class,
                () -> client.renameChapter(5, "دوسرا عنوان"));
        assertEquals(Category.CONFLICT, staleError.getCategory());
        assertEquals(1, stub.revisionReadCount);
    }

    @Test
    void rejectsWriteWhenChapterWasNeverRead() {
        RemoteStub stub = new RemoteStub();
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        RemoteAccessException ex = assertThrows(
                RemoteAccessException.class,
                () -> client.renameChapter(9, "عنوان"));
        assertEquals(Category.CONFLICT, ex.getCategory());
        assertEquals(0, stub.revisionReadCount);
        assertEquals(0, stub.writeCalls);
    }

    @Test
    void mapsRemoteBusinessExceptionCategories() {
        RemoteStub stub = new RemoteStub();
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);
        client.getChapter(1);

        stub.businessError = new RemoteBusinessException(
                RemoteFailureTypeEnum.VALIDATION, "عنوان خالی ہے۔");
        RemoteAccessException validation = assertThrows(
                RemoteAccessException.class,
                () -> client.createChapter(""));
        assertEquals(Category.VALIDATION, validation.getCategory());

        stub.businessError = new RemoteBusinessException(
                RemoteFailureTypeEnum.CONFLICT, "مواد تبدیل ہو چکا ہے۔");
        RemoteAccessException conflict = assertThrows(
                RemoteAccessException.class,
                () -> client.renameChapter(1, "عنوان"));
        assertEquals(Category.CONFLICT, conflict.getCategory());
    }

    @Test
    void submitExerciseMapsTransportFailureToUnknownOutcomeWithoutRetry() {
        RemoteStub stub = new RemoteStub();
        stub.submitRemoteError = new RemoteException("connection reset");
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        ExerciseSubmissionDTO submission = new ExerciseSubmissionDTO(
                "ex-1", 1, true, Collections.emptyList());

        RemoteAccessException ex = assertThrows(
                RemoteAccessException.class,
                () -> client.submitExercise(submission));
        assertEquals(Category.UNKNOWN_OUTCOME, ex.getCategory());
        assertEquals(1, stub.submitCalls);
    }

    @Test
    void submitDistinguishesARefusedConnectionFromAnErrorReturnedByTheServer() {
        RemoteStub stub = new RemoteStub();
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);
        ExerciseSubmissionDTO submission = new ExerciseSubmissionDTO(
                "ex-1", 1, true, Collections.emptyList());

        stub.submitRemoteError = new ConnectException("Connection refused before the call");
        RemoteAccessException refused = assertThrows(RemoteAccessException.class,
                () -> client.submitExercise(submission));
        assertEquals(Category.TRANSPORT, refused.getCategory());

        stub.submitRemoteError = new ServerException("Exception returned by the server", new ConnectException("Failed"));
        RemoteAccessException uncertain = assertThrows(RemoteAccessException.class,
                () -> client.submitExercise(submission));
        assertEquals(Category.UNKNOWN_OUTCOME, uncertain.getCategory());
        assertEquals(2, stub.submitCalls);
    }

    @Test
    void rejectsIncompatibleContractVersionAndSupportsExplicitReconnect() {
        RemoteStub stub = new RemoteStub();
        stub.contractVersion = "9.9";
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        RemoteAccessException incompatible = assertThrows(
                RemoteAccessException.class,
                client::listChapters);
        assertEquals(Category.TRANSPORT, incompatible.getCategory());

        stub.contractVersion = ContractVersion.CURRENT;
        client.reconnect();
        assertTrue(client.listChapters().isEmpty());
    }

    @Test
    void mapsLookupNotBoundExceptionToTransport() {
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> {
            throw new NotBoundException("missing");
        });

        RemoteAccessException ex = assertThrows(
                RemoteAccessException.class,
                client::listChapters);
        assertEquals(Category.TRANSPORT, ex.getCategory());
    }

    @Test
    void keepsRevisionTokensIndependentAcrossChapters() {
        RemoteStub stub = new RemoteStub();
        stub.revisionsByChapter.put(1, "rev-A");
        stub.revisionsByChapter.put(2, "rev-B");
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        client.getChapter(1);
        client.getChapter(2);

        client.renameChapter(1, "باب الف");
        assertEquals("rev-A", stub.lastExpectedRevision);

        RemoteAccessException secondWriteToA = assertThrows(
                RemoteAccessException.class,
                () -> client.renameChapter(1, "باب الف دوم"));
        assertEquals(Category.CONFLICT, secondWriteToA.getCategory());

        client.renameChapter(2, "باب ب");
        assertEquals("rev-B", stub.lastExpectedRevision);
    }

    @Test
    void mapsRemoteBusinessExceptionBusinessToBusinessCategory() {
        RemoteStub stub = new RemoteStub();
        stub.businessError = new RemoteBusinessException(
                RemoteFailureTypeEnum.BUSINESS, "کارروائی ممکن نہیں ہے۔");
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        RemoteAccessException ex = assertThrows(
                RemoteAccessException.class,
                () -> client.createChapter("باب"));
        assertEquals(Category.BUSINESS, ex.getCategory());
        assertEquals("کارروائی ممکن نہیں ہے۔", ex.getMessage());
    }

    @Test
    void mapsRemoteBusinessExceptionServerToServerCategory() {
        RemoteStub stub = new RemoteStub();
        stub.businessError = new RemoteBusinessException(
                RemoteFailureTypeEnum.SERVER, "سرور میں اندرونی خرابی ہے۔");
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        RemoteAccessException ex = assertThrows(
                RemoteAccessException.class,
                () -> client.createChapter("باب"));
        assertEquals(Category.SERVER, ex.getCategory());
        assertEquals("سرور میں اندرونی خرابی ہے۔", ex.getMessage());
    }

    @Test
    void reconnectSwitchesToNewStubInstance() {
        RemoteStub stub1 = new RemoteStub();
        RemoteStub stub2 = new RemoteStub();
        AtomicInteger lookupCount = new AtomicInteger(0);
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(
                () -> lookupCount.getAndIncrement() == 0 ? stub1 : stub2);

        client.listChapters();
        assertEquals(1, stub1.listChaptersCalls);
        assertEquals(0, stub2.listChaptersCalls);

        client.reconnect();
        client.listChapters();
        assertEquals(1, stub1.listChaptersCalls);
        assertEquals(1, stub2.listChaptersCalls);
    }

    @Test
    void fetchesRevisionTokenBeforeReadingChapterData() {
        RemoteStub stub = new RemoteStub();
        stub.revision = "rev-before";
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        client.getChapter(5);
        assertEquals(Arrays.asList("getChapterRevision:5", "getChapter:5"), stub.callLog);
    }

    @Test
    void allowsTwoConsecutiveWritesAfterReReadingChapter() {
        RemoteStub stub = new RemoteStub();
        stub.revisionsByChapter.put(5, "rev-1");
        BusinessFacadeRmiClient client = new BusinessFacadeRmiClient(() -> stub);

        client.getChapter(5);
        client.renameChapter(5, "عنوان اول");
        assertEquals("rev-1", stub.lastExpectedRevision);

        stub.revisionsByChapter.put(5, "rev-2");
        client.getChapter(5);
        client.renameChapter(5, "عنوان دوم");
        assertEquals("rev-2", stub.lastExpectedRevision);
        assertEquals(2, stub.revisionReadCount);
    }

    private static final class RemoteStub implements RemoteBusinessFacade {
        String contractVersion = ContractVersion.CURRENT;
        String revision = "rev-1";
        final Map<Integer, String> revisionsByChapter = new HashMap<>();
        final List<String> callLog = new ArrayList<>();
        String lastExpectedRevision;
        int revisionReadCount;
        int writeCalls;
        int submitCalls;
        int listChaptersCalls;
        RemoteBusinessException businessError;
        RemoteException submitRemoteError;

        @Override
        public String getContractVersion() {
            return contractVersion;
        }

        @Override
        public String getChapterRevision(int chapterId) {
            revisionReadCount++;
            callLog.add("getChapterRevision:" + chapterId);
            return revisionsByChapter.getOrDefault(chapterId, revision);
        }

        @Override
        public int createChapter(String title) throws RemoteBusinessException {
            if (businessError != null) {
                throw businessError;
            }
            return 1;
        }

        @Override
        public List<UC1ChapterDTO> listChapters() {
            listChaptersCalls++;
            return Collections.emptyList();
        }

        @Override
        public UC1ChapterDTO getChapter(int chapterId) {
            callLog.add("getChapter:" + chapterId);
            return new UC1ChapterDTO(chapterId, "باب");
        }

        @Override
        public void renameChapter(int chapterId, String title, String expectedRevision)
                throws RemoteBusinessException {
            writeCalls++;
            lastExpectedRevision = expectedRevision;
            if (businessError != null) {
                throw businessError;
            }
        }

        @Override
        public UC12ResultsDTO submitExercise(ExerciseSubmissionDTO submission)
                throws RemoteException {
            submitCalls++;
            if (submitRemoteError != null) {
                throw submitRemoteError;
            }
            return null;
        }

        @Override public void deleteChapter(int chapterId, boolean confirmed, String expectedRevision) {}
        @Override public List<UC2ChapterComponentDTO> getStructure(int chapterId) { return Collections.emptyList(); }
        @Override public void saveStructure(int chapterId, List<UC2ChapterComponentDTO> components, String expectedRevision) {}
        @Override public List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId) { return Collections.emptyList(); }
        @Override public UC3ComponentContentDTO getContent(int chapterId, int componentId) { return null; }
        @Override public void saveContent(int chapterId, int componentId, String persian, String urdu, String expectedRevision) {}
        @Override public void removeContent(int chapterId, int componentId, String expectedRevision) {}
        @Override public int addEntry(int chapterId, String persianWord, String urduMeaning, String expectedRevision) { return 0; }
        @Override public void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning, String expectedRevision) {}
        @Override public void deleteEntry(int chapterId, int entryId, boolean confirmed, String expectedRevision) {}
        @Override public List<UC4GlossaryEntryDTO> listForAdmin(int chapterId) { return Collections.emptyList(); }
        @Override public List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode) { return Collections.emptyList(); }
        @Override public ExerciseConfigurationDTO getExerciseConfiguration(int chapterId) { return null; }
        @Override public void saveExerciseConfiguration(ExerciseConfigurationDTO configuration, String expectedRevision) {}
        @Override public List<Integer> getQuestionOrder(int chapterId) { return Collections.emptyList(); }
        @Override public void saveQuestionOrder(int chapterId, List<Integer> questionIds, String expectedRevision) {}
        @Override public int createMCQ(UC5MultipleChoiceQuestionDTO question, String expectedRevision) { return 0; }
        @Override public List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId) { return Collections.emptyList(); }
        @Override public UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId) { return null; }
        @Override public void updateMCQ(UC5MultipleChoiceQuestionDTO question, String expectedRevision) {}
        @Override public void deleteMCQ(int chapterId, int questionId, boolean confirmed, String expectedRevision) {}
        @Override public List<UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(int chapterId, int questionId) { return null; }
        @Override public int addVocabularyMatchingQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs, String expectedRevision) { return 0; }
        @Override public void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPairDTO> pairs, String expectedRevision) {}
        @Override public void deleteVocabularyMatchingQuestion(int chapterId, int questionId, boolean confirmed, String expectedRevision) {}
        @Override public boolean isSentenceCompletionEnabled(int chapterId) { return false; }
        @Override public List<UC7SentenceCompletionQuestionDTO> listSentenceCompletionQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC7SentenceCompletionQuestionDTO getSentenceCompletionQuestion(int questionId) { return null; }
        @Override public int addSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question, String expectedRevision) { return 0; }
        @Override public void updateSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question, String expectedRevision) {}
        @Override public void deleteSentenceCompletionQuestion(int chapterId, int questionId, boolean confirmed, String expectedRevision) {}
        @Override public boolean isTranslationEnabled(int chapterId) { return false; }
        @Override public List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC8TranslationQuestionDTO getTranslationQuestion(int questionId) { return null; }
        @Override public int addTranslationQuestion(UC8TranslationQuestionDTO question, String expectedRevision) { return 0; }
        @Override public void updateTranslationQuestion(UC8TranslationQuestionDTO question, String expectedRevision) {}
        @Override public void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed, String expectedRevision) {}
        @Override public boolean isPersianTypingEnabled(int chapterId) { return false; }
        @Override public List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId) { return Collections.emptyList(); }
        @Override public UC9PersianTypingQuestionDTO getPersianTypingQuestion(int chapterId, int questionId) { return null; }
        @Override public int addPersianTypingQuestion(UC9PersianTypingQuestionDTO question, String expectedRevision) { return 0; }
        @Override public void updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question, String expectedRevision) {}
        @Override public void deletePersianTypingQuestion(int chapterId, int questionId, boolean confirmed, String expectedRevision) {}
        @Override public UC10ChapterReadingDTO readChapter(int chapterId) { return null; }
        @Override public ExercisePresentationDTO startExercise(int chapterId) { return null; }
    }
}
