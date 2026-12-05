package edu.persianlearningapp.client;

import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import javax.swing.SwingUtilities;

import edu.persianlearningapp.DTO.LearningEventDTO;
import edu.persianlearningapp.client.RemoteAccessException.Category;
import edu.persianlearningapp.observer.LearningEventSource;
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

public class BusinessFacadeRmiClient implements IClientBusinessFacade {

    @FunctionalInterface
    interface RemoteLookup {
        Remote lookup() throws RemoteException, NotBoundException;
    }

    private final RemoteLookup remoteLookup;
    private final Map<Integer, String> chapterRevisions = new ConcurrentHashMap<>();
    private volatile RemoteBusinessFacade remoteFacade;
    private volatile LearningEventSource eventSource;

    public BusinessFacadeRmiClient(String host, int port, String serviceName) {
        this(host, port, serviceName, null);
    }

    public BusinessFacadeRmiClient(String host, int port, String serviceName,
            LearningEventSource eventSource) {
        this(() -> {
            Registry registry = LocateRegistry.getRegistry(host, port);
            return registry.lookup(serviceName);
        });
        if (host == null || host.trim().isEmpty()) {
            throw new RemoteAccessException(Category.VALIDATION, "سرور کا پتہ درست نہیں ہے۔");
        }
        if (port < 1 || port > 65535) {
            throw new RemoteAccessException(Category.VALIDATION, "سرور پورٹ درست نہیں ہے۔");
        }
        if (serviceName == null || serviceName.trim().isEmpty()) {
            throw new RemoteAccessException(Category.VALIDATION, "سروس کا نام درست نہیں ہے۔");
        }
        this.eventSource = eventSource;
    }

    public void setEventSource(LearningEventSource eventSource) {
        this.eventSource = eventSource;
    }

    BusinessFacadeRmiClient(RemoteLookup remoteLookup) {
        this.remoteLookup = Objects.requireNonNull(remoteLookup, "remoteLookup");
    }

    @Override
    public synchronized void reconnect() {
        this.remoteFacade = null;
        ensureConnected();
    }

    private synchronized RemoteBusinessFacade ensureConnected() {
        if (remoteFacade != null) {
            return remoteFacade;
        }
        try {
            Remote lookedUp = remoteLookup.lookup();
            if (!(lookedUp instanceof RemoteBusinessFacade)) {
                throw new RemoteAccessException(
                        Category.TRANSPORT,
                        "سرور سے متوقع ریموٹ سروس دستیاب نہیں ہے۔");
            }
            RemoteBusinessFacade candidate = (RemoteBusinessFacade) lookedUp;
            String serverVersion = candidate.getContractVersion();
            if (!ContractVersion.isCompatible(serverVersion)) {
                throw new RemoteAccessException(
                        Category.TRANSPORT,
                        "کلائنٹ اور سرور کے ورژن مطابقت نہیں رکھتے۔");
            }
            this.remoteFacade = candidate;
            return candidate;
        } catch (RemoteAccessException e) {
            throw e;
        } catch (NotBoundException e) {
            throw new RemoteAccessException(
                    Category.TRANSPORT,
                    "ریموٹ سروس رجسٹری میں موجود نہیں ہے۔",
                    e);
        } catch (RemoteException e) {
            throw new RemoteAccessException(
                    Category.TRANSPORT,
                    "سرور سے رابطہ قائم نہیں ہو سکا۔",
                    e);
        }
    }

    @Override
    public int createChapter(String title) {
        try {
            int id = ensureConnected().createChapter(title);
            publishEvent("CHAPTER_CREATED", id);
            return id;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC1ChapterDTO> listChapters() {
        try {
            return ensureConnected().listChapters();
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC1ChapterDTO getChapter(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC1ChapterDTO chapter = remote.getChapter(chapterId);
            refreshChapterRevision(remote, chapterId);
            return chapter;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC10ChapterReadingDTO readChapter(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC10ChapterReadingDTO reading = remote.readChapter(chapterId);
            refreshChapterRevision(remote, chapterId);
            return reading;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void renameChapter(int chapterId, String title) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().renameChapter(chapterId, title, expectedRevision);
            chapterRevisions.remove(chapterId);
            publishEvent("CHAPTER_UPDATED", chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void deleteChapter(int chapterId, boolean confirmed) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().deleteChapter(chapterId, confirmed, expectedRevision);
            chapterRevisions.remove(chapterId);
            publishEvent("CHAPTER_DELETED", chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC2ChapterComponentDTO> getStructure(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC2ChapterComponentDTO> result = remote.getStructure(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void saveStructure(int chapterId, List<UC2ChapterComponentDTO> components) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().saveStructure(chapterId, components, expectedRevision);
            chapterRevisions.remove(chapterId);
            publishEvent("STRUCTURE_UPDATED", chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC2ChapterComponentDTO> result = remote.listConfiguredComponents(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC3ComponentContentDTO getContent(int chapterId, int componentId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC3ComponentContentDTO result = remote.getContent(chapterId, componentId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void saveContent(int chapterId, int componentId, String persian, String urdu) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().saveContent(chapterId, componentId, persian, urdu, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void removeContent(int chapterId, int componentId) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().removeContent(chapterId, componentId, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public int addEntry(int chapterId, String persianWord, String urduMeaning) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            int entryId = ensureConnected().addEntry(chapterId, persianWord, urduMeaning, expectedRevision);
            chapterRevisions.remove(chapterId);
            publishEvent("GLOSSARY_UPDATED", chapterId);
            return entryId;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().editEntry(chapterId, entryId, persianWord, urduMeaning, expectedRevision);
            chapterRevisions.remove(chapterId);
            publishEvent("GLOSSARY_UPDATED", chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void deleteEntry(int chapterId, int entryId, boolean confirmed) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().deleteEntry(chapterId, entryId, confirmed, expectedRevision);
            chapterRevisions.remove(chapterId);
            publishEvent("GLOSSARY_UPDATED", chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC4GlossaryEntryDTO> listForAdmin(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC4GlossaryEntryDTO> result = remote.listForAdmin(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode) {
        try {
            return ensureConnected().listForLearner(chapterId, mode);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public ExerciseConfigurationDTO getExerciseConfiguration(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            ExerciseConfigurationDTO result = remote.getExerciseConfiguration(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void saveExerciseConfiguration(ExerciseConfigurationDTO configuration) {
        int chapterId = requireChapterId(configuration == null ? 0 : configuration.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().saveExerciseConfiguration(configuration, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<Integer> getQuestionOrder(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<Integer> result = remote.getQuestionOrder(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().saveQuestionOrder(chapterId, questionIds, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC6VocabularyMatchingQuestionDTO> result = remote.listVocabularyMatchingQuestions(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(int chapterId, int questionId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC6VocabularyMatchingQuestionDTO result = remote.getVocabularyMatchingQuestion(chapterId, questionId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public int addVocabularyMatchingQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            int questionId = ensureConnected().addVocabularyMatchingQuestion(
                    chapterId, prompt, pairs, expectedRevision);
            chapterRevisions.remove(chapterId);
            return questionId;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt,
            List<UC6MatchingPairDTO> pairs) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().editVocabularyMatchingQuestion(
                    chapterId, questionId, prompt, pairs, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void deleteVocabularyMatchingQuestion(int chapterId, int questionId, boolean confirmed) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().deleteVocabularyMatchingQuestion(
                    chapterId, questionId, confirmed, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public boolean isSentenceCompletionEnabled(int chapterId) {
        try {
            return ensureConnected().isSentenceCompletionEnabled(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC7SentenceCompletionQuestionDTO> listSentenceCompletionQuestions(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC7SentenceCompletionQuestionDTO> result = remote.listSentenceCompletionQuestions(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC7SentenceCompletionQuestionDTO getSentenceCompletionQuestion(int questionId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC7SentenceCompletionQuestionDTO result = remote.getSentenceCompletionQuestion(questionId);
            if (result != null && result.getChapterId() > 0) {
                refreshChapterRevision(remote, result.getChapterId());
            }
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public int addSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            int id = ensureConnected().addSentenceCompletionQuestion(question, expectedRevision);
            chapterRevisions.remove(chapterId);
            return id;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void updateSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().updateSentenceCompletionQuestion(question, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void deleteSentenceCompletionQuestion(int chapterId, int questionId, boolean confirmed) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().deleteSentenceCompletionQuestion(
                    chapterId, questionId, confirmed, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public boolean isTranslationEnabled(int chapterId) {
        try {
            return ensureConnected().isTranslationEnabled(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC8TranslationQuestionDTO> result = remote.listTranslationQuestions(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC8TranslationQuestionDTO getTranslationQuestion(int questionId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC8TranslationQuestionDTO result = remote.getTranslationQuestion(questionId);
            if (result != null && result.getChapterId() > 0) {
                refreshChapterRevision(remote, result.getChapterId());
            }
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public int addTranslationQuestion(UC8TranslationQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            int id = ensureConnected().addTranslationQuestion(question, expectedRevision);
            chapterRevisions.remove(chapterId);
            return id;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void updateTranslationQuestion(UC8TranslationQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().updateTranslationQuestion(question, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().deleteTranslationQuestion(
                    chapterId, questionId, confirmed, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public boolean isPersianTypingEnabled(int chapterId) {
        try {
            return ensureConnected().isPersianTypingEnabled(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC9PersianTypingQuestionDTO> result = remote.listPersianTypingQuestions(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC9PersianTypingQuestionDTO getPersianTypingQuestion(int chapterId, int questionId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC9PersianTypingQuestionDTO result = remote.getPersianTypingQuestion(chapterId, questionId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public int addPersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            int id = ensureConnected().addPersianTypingQuestion(question, expectedRevision);
            chapterRevisions.remove(chapterId);
            return id;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().updatePersianTypingQuestion(question, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void deletePersianTypingQuestion(int chapterId, int questionId, boolean confirmed) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().deletePersianTypingQuestion(
                    chapterId, questionId, confirmed, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public int createMCQ(UC5MultipleChoiceQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            int id = ensureConnected().createMCQ(question, expectedRevision);
            chapterRevisions.remove(chapterId);
            return id;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            List<UC5MultipleChoiceQuestionDTO> result = remote.listMCQs(chapterId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId) {
        try {
            RemoteBusinessFacade remote = ensureConnected();
            UC5MultipleChoiceQuestionDTO result = remote.getMCQ(chapterId, questionId);
            refreshChapterRevision(remote, chapterId);
            return result;
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void updateMCQ(UC5MultipleChoiceQuestionDTO question) {
        int chapterId = requireChapterId(question == null ? 0 : question.getChapterId());
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().updateMCQ(question, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public void deleteMCQ(int chapterId, int questionId, boolean confirmed) {
        String expectedRevision = requireStoredRevision(chapterId);
        try {
            ensureConnected().deleteMCQ(chapterId, questionId, confirmed, expectedRevision);
            chapterRevisions.remove(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public ExercisePresentationDTO startExercise(int chapterId) {
        try {
            return ensureConnected().startExercise(chapterId);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw transportFailure(e);
        }
    }

    @Override
    public UC12ResultsDTO submitExercise(ExerciseSubmissionDTO submission) {
        try {
            return ensureConnected().submitExercise(submission);
        } catch (RemoteBusinessException e) {
            throw translateBusinessException(e);
        } catch (RemoteException e) {
            throw new RemoteAccessException(
                    Category.UNKNOWN_OUTCOME,
                    "مشق جمع کرانے کا نتیجہ معلوم نہیں ہو سکا کیونکہ سرور سے رابطہ منقطع ہو گیا۔",
                    e);
        }
    }

    private void refreshChapterRevision(RemoteBusinessFacade remote, int chapterId)
            throws RemoteException, RemoteBusinessException {
        if (chapterId > 0) {
            String revision = remote.getChapterRevision(chapterId);
            if (revision != null) {
                chapterRevisions.put(chapterId, revision);
            }
        }
    }

    private int requireChapterId(int chapterId) {
        if (chapterId <= 0) {
            throw new RemoteAccessException(Category.VALIDATION, "باب کی شناخت درست نہیں ہے۔");
        }
        return chapterId;
    }

    private String requireStoredRevision(int chapterId) {
        requireChapterId(chapterId);
        String revision = chapterRevisions.get(chapterId);
        if (revision == null) {
            throw new RemoteAccessException(
                    Category.CONFLICT,
                    "باب کی تازہ معلومات لوڈ نہیں ہیں۔ براہِ کرم باب دوبارہ لوڈ کریں۔");
        }
        return revision;
    }

    private RemoteAccessException translateBusinessException(RemoteBusinessException e) {
        Category category = mapFailureCategory(e.getFailureType());
        return new RemoteAccessException(category, e.getMessage(), e);
    }

    private Category mapFailureCategory(RemoteFailureTypeEnum failureType) {
        switch (failureType) {
        case VALIDATION:
            return Category.VALIDATION;
        case CONFLICT:
            return Category.CONFLICT;
        case SERVER:
            return Category.SERVER;
        case BUSINESS:
        default:
            return Category.BUSINESS;
        }
    }

    private void publishEvent(String type, int chapterId) {
        LearningEventSource target = this.eventSource;
        if (target != null) {
            Runnable task = () -> target.publish(new LearningEventDTO(type, chapterId));
            if (SwingUtilities.isEventDispatchThread()) {
                task.run();
            } else {
                SwingUtilities.invokeLater(task);
            }
        }
    }

    private RemoteAccessException transportFailure(RemoteException e) {
        return new RemoteAccessException(
                Category.TRANSPORT,
                "سرور سے رابطہ منقطع ہو گیا یا جواب موصول نہیں ہوا۔",
                e);
    }
}
