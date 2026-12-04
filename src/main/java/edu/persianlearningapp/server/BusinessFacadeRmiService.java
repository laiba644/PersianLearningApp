package edu.persianlearningapp.server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.IExerciseDTOMapper;
import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.business.IUC12ResultsBO;
import edu.persianlearningapp.server.business.ExerciseSessionRegistry;
import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteBusinessFacade;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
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

final class BusinessFacadeRmiService implements RemoteBusinessFacade {
    private static final Logger LOGGER = Logger.getLogger(BusinessFacadeRmiService.class.getName());
    private final IBusinessFacade business;
    private final IntFunction<String> chapterRevisionLookup;
    private final ChapterRenamer chapterRenamer;
    private final ChapterDeleter chapterDeleter;
    private final ChapterWrite chapterWrite;
    private final IExerciseDTOMapper exerciseMapper;
    private final ExerciseSessionRegistry exerciseSessions;
    private final IUC12ResultsBO exerciseResults;

    BusinessFacadeRmiService(IBusinessFacade business,
            IntFunction<String> chapterRevisionLookup, ChapterRenamer chapterRenamer,
            ChapterDeleter chapterDeleter, ChapterWrite chapterWrite,
            IExerciseDTOMapper exerciseMapper, ExerciseSessionRegistry exerciseSessions,
            IUC12ResultsBO exerciseResults) {
        this.business = Objects.requireNonNull(business, "business");
        this.chapterRevisionLookup = Objects.requireNonNull(chapterRevisionLookup, "chapterRevisionLookup");
        this.chapterRenamer = Objects.requireNonNull(chapterRenamer, "chapterRenamer");
        this.chapterDeleter = Objects.requireNonNull(chapterDeleter, "chapterDeleter");
        this.chapterWrite = Objects.requireNonNull(chapterWrite, "chapterWrite");
        this.exerciseMapper = Objects.requireNonNull(exerciseMapper, "exerciseMapper");
        this.exerciseSessions = Objects.requireNonNull(exerciseSessions, "exerciseSessions");
        this.exerciseResults = Objects.requireNonNull(exerciseResults, "exerciseResults");
    }

    @Override
    public String getContractVersion() {
        return ContractVersion.CURRENT;
    }

    // Serialize database calls while the server uses one shared JDBC connection.
    @Override
    public synchronized List<UC1ChapterDTO> listChapters() throws RemoteBusinessException {
        try {
            return new ArrayList<>(business.listChapters());
        } catch (BusinessException failure) {
            LOGGER.log(Level.FINE, "Business rule blocked the chapter list", failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The chapter list is unavailable.");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.SEVERE, "Could not load chapters", failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not load chapters.");
        }
    }

    @Override
    public synchronized String getChapterRevision(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> chapterRevisionLookup.apply(chapterId));
    }

    @Override
    public synchronized int createChapter(String title)
            throws RemoteBusinessException {
        if (title == null || title.trim().isEmpty()) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A chapter title is required.");
        }

        try {
            return business.createChapter(title);
        } catch (BusinessException failure) {
            LOGGER.log(Level.FINE, "Chapter creation rejected by a business rule", failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The chapter could not be created. Check the title and try again.");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.SEVERE, "Chapter creation failed", failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not create the chapter.");
        }
    }

    @Override
    public synchronized UC1ChapterDTO getChapter(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> business.getChapter(chapterId));
    }

    @Override
    public synchronized void renameChapter(int chapterId, String title, String expectedRevision)
            throws RemoteBusinessException {
        if (chapterId <= 0 || title == null || title.trim().isEmpty()) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive chapter ID and title are required.");
        }
        long revision = parseRevision(expectedRevision);

        boolean renamed;
        try {
            renamed = chapterRenamer.rename(chapterId, title, revision);
        } catch (BusinessException failure) {
            LOGGER.log(Level.FINE, "Chapter rename rejected for ID " + chapterId, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The chapter could not be renamed. Check the title and reload the chapter.");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.SEVERE, "Chapter rename failed for ID " + chapterId, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not rename the chapter.");
        }

        if (!renamed) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.CONFLICT,
                    "The chapter changed after it was loaded. Reload it and try again.");
        }
    }

    @Override
    public synchronized void deleteChapter(int chapterId, boolean confirmed, String expectedRevision)
            throws RemoteBusinessException {
        if (chapterId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive chapter ID is required.");
        }
        if (!confirmed) {
            return;
        }
        long revision = parseRevision(expectedRevision);

        boolean deleted;
        try {
            deleted = chapterDeleter.delete(chapterId, revision);
        } catch (BusinessException failure) {
            LOGGER.log(Level.FINE, "Chapter deletion rejected for ID " + chapterId, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The chapter could not be deleted.");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.SEVERE, "Chapter deletion failed for ID " + chapterId, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not delete the chapter.");
        }

        if (!deleted) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.CONFLICT,
                    "The chapter changed or was deleted. Reload the chapter list and try again.");
        }
    }

    @Override
    public synchronized List<UC2ChapterComponentDTO> getStructure(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> new ArrayList<>(business.getStructure(chapterId)));
    }

    @Override
    public synchronized void saveStructure(
            int chapterId,
            List<UC2ChapterComponentDTO> components,
            String expectedRevision)
            throws RemoteBusinessException {
        if (chapterId <= 0 || components == null) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive chapter ID and component list are required.");
        }
        writeChapterChange(chapterId, expectedRevision, "chapter structure",
                () -> business.saveStructure(chapterId, components));
    }

    @Override
    public synchronized List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId,
                () -> new ArrayList<>(business.listConfiguredComponents(chapterId)));
    }

    @Override
    public synchronized UC3ComponentContentDTO getContent(int chapterId, int componentId)
            throws RemoteBusinessException {
        if (componentId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "The component ID must be positive.");
        }
        // A configured component can exist without any saved content.
        return readChapterData(chapterId, () -> business.getContent(chapterId, componentId));
    }

    @Override
    public synchronized void saveContent(
            int chapterId,
            int componentId,
            String persian,
            String urdu,
            String expectedRevision)
            throws RemoteBusinessException {
        requireComponentIds(chapterId, componentId);
        writeChapterChange(chapterId, expectedRevision, "component content",
                () -> business.saveContent(chapterId, componentId, persian, urdu));
    }

    @Override
    public synchronized void removeContent(int chapterId, int componentId, String expectedRevision)
            throws RemoteBusinessException {
        requireComponentIds(chapterId, componentId);
        writeChapterChange(chapterId, expectedRevision, "component content",
                () -> business.removeContent(chapterId, componentId));
    }

    @Override
    public synchronized int addEntry(
            int chapterId,
            String persianWord,
            String urduMeaning,
            String expectedRevision)
            throws RemoteBusinessException {
        requirePositiveChapterId(chapterId);
        int[] createdId = new int[1];
        writeChapterChange(chapterId, expectedRevision, "glossary",
                () -> createdId[0] = business.addEntry(chapterId, persianWord, urduMeaning));
        return createdId[0];
    }

    @Override
    public synchronized void editEntry(
            int chapterId,
            int entryId,
            String persianWord,
            String urduMeaning,
            String expectedRevision)
            throws RemoteBusinessException {
        requireGlossaryEntryIds(chapterId, entryId);
        writeChapterChange(chapterId, expectedRevision, "glossary",
                () -> business.editEntry(chapterId, entryId, persianWord, urduMeaning));
    }

    @Override
    public synchronized void deleteEntry(
            int chapterId,
            int entryId,
            boolean confirmed,
            String expectedRevision)
            throws RemoteBusinessException {
        if (!confirmed) {
            return;
        }
        requireGlossaryEntryIds(chapterId, entryId);
        writeChapterChange(chapterId, expectedRevision, "glossary",
                () -> business.deleteEntry(chapterId, entryId, true));
    }

    @Override
    public synchronized List<UC4GlossaryEntryDTO> listForAdmin(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> new ArrayList<>(business.listForAdmin(chapterId)));
    }

    @Override
    public synchronized List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode)
            throws RemoteBusinessException {
        if (mode == null) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A learning mode is required.");
        }
        return loadChapter(chapterId, () -> new ArrayList<>(business.listForLearner(chapterId, mode)));
    }

    @Override
    public synchronized ExerciseConfigurationDTO getExerciseConfiguration(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> business.getExerciseConfiguration(chapterId));
    }

    @Override
    public synchronized void saveExerciseConfiguration(
            ExerciseConfigurationDTO configuration,
            String expectedRevision)
            throws RemoteBusinessException {
        if (configuration == null || configuration.getChapterId() <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "Exercise settings with a positive chapter ID are required.");
        }
        writeChapterChange(configuration.getChapterId(), expectedRevision, "exercise settings",
                () -> business.saveExerciseConfiguration(configuration));
    }

    @Override
    public synchronized List<Integer> getQuestionOrder(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> new ArrayList<>(business.getQuestionOrder(chapterId)));
    }

    @Override
    public synchronized void saveQuestionOrder(
            int chapterId,
            List<Integer> questionIds,
            String expectedRevision)
            throws RemoteBusinessException {
        if (chapterId <= 0 || questionIds == null) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive chapter ID and question order are required.");
        }
        List<Integer> newOrder = new ArrayList<>(questionIds);
        Set<Integer> requestedIds = new HashSet<>();
        for (Integer id : newOrder) {
            if (id == null || id <= 0 || !requestedIds.add(id)) {
                throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                        "Question IDs must be positive and may appear only once.");
            }
        }
        writeChapterChange(chapterId, expectedRevision, "question order",
                () -> {
                    List<Integer> savedIds = business.getQuestionOrder(chapterId);
                    if (newOrder.size() != savedIds.size()
                            || !requestedIds.equals(new HashSet<>(savedIds))) {
                        throw new BusinessException("The order must include only this chapter's questions.");
                    }
                    business.saveQuestionOrder(chapterId, newOrder);
                });
    }

    @Override
    public synchronized int createMCQ(UC5MultipleChoiceQuestionDTO question, String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = requireMcqChapterId(question);
        int[] createdId = new int[1];
        writeChapterChange(chapterId, expectedRevision, "MCQ",
                () -> createdId[0] = business.createMCQ(question));
        return createdId[0];
    }

    @Override
    public synchronized List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> new ArrayList<>(business.listMCQs(chapterId)));
    }

    @Override
    public synchronized UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId)
            throws RemoteBusinessException {
        if (questionId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive question ID is required.");
        }
        return loadChapter(chapterId, () -> business.getMCQ(chapterId, questionId));
    }

    @Override
    public synchronized void updateMCQ(UC5MultipleChoiceQuestionDTO question, String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = requireMcqChapterId(question);
        if (question.getQuestionId() <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive question ID is required.");
        }
        writeChapterChange(chapterId, expectedRevision, "MCQ",
                () -> business.updateMCQ(question));
    }

    @Override
    public synchronized void deleteMCQ(
            int chapterId,
            int questionId,
            boolean confirmed,
            String expectedRevision)
            throws RemoteBusinessException {
        if (!confirmed) {
            return;
        }
        if (chapterId <= 0 || questionId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "Positive chapter and question IDs are required.");
        }
        writeChapterChange(chapterId, expectedRevision, "MCQ",
                () -> business.deleteMCQ(chapterId, questionId, true));
    }

    @Override
    public synchronized List<UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(
            int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId,
                () -> new ArrayList<>(business.listVocabularyMatchingQuestions(chapterId)));
    }

    @Override
    public synchronized UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(
            int chapterId,
            int questionId)
            throws RemoteBusinessException {
        requirePositiveQuestionId(questionId);
        return loadChapter(chapterId,
                () -> business.getVocabularyMatchingQuestion(chapterId, questionId));
    }

    @Override
    public synchronized int addVocabularyMatchingQuestion(
            int chapterId,
            String prompt,
            List<UC6MatchingPairDTO> pairs,
            String expectedRevision)
            throws RemoteBusinessException {
        requirePositiveChapterId(chapterId);
        int[] questionId = new int[1];
        writeChapterChange(chapterId, expectedRevision, "vocabulary matching",
                () -> questionId[0] = business.addVocabularyMatchingQuestion(chapterId, prompt, pairs));
        return questionId[0];
    }

    @Override
    public synchronized void editVocabularyMatchingQuestion(
            int chapterId,
            int questionId,
            String prompt,
            List<UC6MatchingPairDTO> pairs,
            String expectedRevision)
            throws RemoteBusinessException {
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(questionId);
        writeChapterChange(chapterId, expectedRevision, "vocabulary matching",
                () -> business.editVocabularyMatchingQuestion(chapterId, questionId, prompt, pairs));
    }

    @Override
    public synchronized void deleteVocabularyMatchingQuestion(
            int chapterId,
            int questionId,
            boolean confirmed,
            String expectedRevision)
            throws RemoteBusinessException {
        if (!confirmed) {
            return;
        }
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(questionId);
        writeChapterChange(chapterId, expectedRevision, "vocabulary matching",
                () -> business.deleteVocabularyMatchingQuestion(chapterId, questionId, true));
    }

    @Override
    public synchronized boolean isSentenceCompletionEnabled(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> business.isSentenceCompletionEnabled(chapterId));
    }

    @Override
    public synchronized List<UC7SentenceCompletionQuestionDTO> listSentenceCompletionQuestions(
            int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId,
                () -> new ArrayList<>(business.listSentenceCompletionQuestions(chapterId)));
    }

    @Override
    public synchronized UC7SentenceCompletionQuestionDTO getSentenceCompletionQuestion(int questionId)
            throws RemoteBusinessException {
        return loadQuestion(questionId, () -> business.getSentenceCompletionQuestion(questionId));
    }

    @Override
    public synchronized int addSentenceCompletionQuestion(
            UC7SentenceCompletionQuestionDTO question,
            String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = question == null ? 0 : question.getChapterId();
        requirePositiveChapterId(chapterId);
        int[] questionId = new int[1];
        writeChapterChange(chapterId, expectedRevision, "sentence completion",
                () -> questionId[0] = business.addSentenceCompletionQuestion(question));
        return questionId[0];
    }

    @Override
    public synchronized void updateSentenceCompletionQuestion(
            UC7SentenceCompletionQuestionDTO question,
            String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = question == null ? 0 : question.getChapterId();
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(question.getQuestionId());
        writeChapterChange(chapterId, expectedRevision, "sentence completion",
                () -> business.updateSentenceCompletionQuestion(question));
    }

    @Override
    public synchronized void deleteSentenceCompletionQuestion(
            int chapterId,
            int questionId,
            boolean confirmed,
            String expectedRevision)
            throws RemoteBusinessException {
        if (!confirmed) {
            return;
        }
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(questionId);
        writeChapterChange(chapterId, expectedRevision, "sentence completion",
                () -> business.deleteSentenceCompletionQuestion(chapterId, questionId, true));
    }

    @Override
    public synchronized boolean isTranslationEnabled(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> business.isTranslationEnabled(chapterId));
    }

    @Override
    public synchronized List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId,
                () -> new ArrayList<>(business.listTranslationQuestions(chapterId)));
    }

    @Override
    public synchronized UC8TranslationQuestionDTO getTranslationQuestion(int questionId)
            throws RemoteBusinessException {
        return loadQuestion(questionId, () -> business.getTranslationQuestion(questionId));
    }

    @Override
    public synchronized int addTranslationQuestion(
            UC8TranslationQuestionDTO question,
            String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = question == null ? 0 : question.getChapterId();
        requirePositiveChapterId(chapterId);
        int[] questionId = new int[1];
        writeChapterChange(chapterId, expectedRevision, "translation",
                () -> questionId[0] = business.addTranslationQuestion(question));
        return questionId[0];
    }

    @Override
    public synchronized void updateTranslationQuestion(
            UC8TranslationQuestionDTO question,
            String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = question == null ? 0 : question.getChapterId();
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(question.getQuestionId());
        writeChapterChange(chapterId, expectedRevision, "translation",
                () -> business.updateTranslationQuestion(question));
    }

    @Override
    public synchronized void deleteTranslationQuestion(
            int chapterId,
            int questionId,
            boolean confirmed,
            String expectedRevision)
            throws RemoteBusinessException {
        if (!confirmed) {
            return;
        }
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(questionId);
        writeChapterChange(chapterId, expectedRevision, "translation",
                () -> business.deleteTranslationQuestion(chapterId, questionId, true));
    }

    @Override
    public synchronized boolean isPersianTypingEnabled(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> business.isPersianTypingEnabled(chapterId));
    }

    @Override
    public synchronized List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId,
                () -> new ArrayList<>(business.listPersianTypingQuestions(chapterId)));
    }

    @Override
    public synchronized UC9PersianTypingQuestionDTO getPersianTypingQuestion(
            int chapterId,
            int questionId)
            throws RemoteBusinessException {
        requirePositiveQuestionId(questionId);
        return loadChapter(chapterId,
                () -> business.getPersianTypingQuestion(chapterId, questionId));
    }

    @Override
    public synchronized int addPersianTypingQuestion(
            UC9PersianTypingQuestionDTO question,
            String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = question == null ? 0 : question.getChapterId();
        requirePositiveChapterId(chapterId);
        int[] questionId = new int[1];
        writeChapterChange(chapterId, expectedRevision, "Persian typing",
                () -> questionId[0] = business.addPersianTypingQuestion(question));
        return questionId[0];
    }

    @Override
    public synchronized void updatePersianTypingQuestion(
            UC9PersianTypingQuestionDTO question,
            String expectedRevision)
            throws RemoteBusinessException {
        int chapterId = question == null ? 0 : question.getChapterId();
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(question.getQuestionId());
        writeChapterChange(chapterId, expectedRevision, "Persian typing",
                () -> business.updatePersianTypingQuestion(question));
    }

    @Override
    public synchronized void deletePersianTypingQuestion(
            int chapterId,
            int questionId,
            boolean confirmed,
            String expectedRevision)
            throws RemoteBusinessException {
        if (!confirmed) {
            return;
        }
        requirePositiveChapterId(chapterId);
        requirePositiveQuestionId(questionId);
        writeChapterChange(chapterId, expectedRevision, "Persian typing",
                () -> business.deletePersianTypingQuestion(chapterId, questionId, true));
    }

    @Override
    public synchronized UC10ChapterReadingDTO readChapter(int chapterId)
            throws RemoteBusinessException {
        return loadChapter(chapterId, () -> business.readChapter(chapterId));
    }

    @Override
    public synchronized ExercisePresentationDTO startExercise(int chapterId)
            throws RemoteBusinessException {
        requirePositiveChapterId(chapterId);
        String revision = getChapterRevision(chapterId);
        UC1ChapterDTO chapter = getChapter(chapterId);
        try {
            IUC11ExerciseAttemptBO attempt = business.startExercise(chapterId);
            if (attempt == null || attempt.getChapterId() != chapterId) {
                throw new IllegalStateException("The exercise attempt does not match the chapter.");
            }
            ExercisePresentationDTO presentation = exerciseMapper.toPresentation(
                    UUID.randomUUID().toString(), chapterId, chapter.getTitle(), attempt.getQuestions());
            if (!revision.equals(getChapterRevision(chapterId))) {
                throw new RemoteBusinessException(RemoteFailureTypeEnum.CONFLICT,
                        "The chapter changed while the exercise was loading. Start again.");
            }
            exerciseSessions.register(presentation, attempt, revision);
            return presentation;
        } catch (BusinessException failure) {
            LOGGER.log(Level.FINE, "Exercise start rejected for chapter " + chapterId);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "This chapter does not have an exercise that can be started.");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.WARNING, "Could not start an exercise for chapter " + chapterId);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not start the exercise.");
        }
    }

    @Override
    public synchronized UC12ResultsDTO submitExercise(ExerciseSubmissionDTO submission)
            throws RemoteBusinessException {
        if (submission == null || submission.getExerciseId() == null
                || submission.getExerciseId().trim().isEmpty() || !submission.isConfirmed()) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A confirmed exercise submission is required.");
        }
        int chapterId = submission.getChapterId();
        requirePositiveChapterId(chapterId);

        try {
            ExerciseSessionRegistry.Session session = exerciseSessions.findOpen(submission.getExerciseId());
            if (session == null) {
                throw unavailableExerciseSession();
            }
            if (session.getPresentation().getChapterId() != chapterId) {
                throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                        "The exercise does not belong to the submitted chapter.");
            }
            if (!session.getChapterRevision().equals(chapterRevisionLookup.apply(chapterId))) {
                throw new RemoteBusinessException(RemoteFailureTypeEnum.CONFLICT,
                        "The chapter changed after the exercise started. Start a new exercise.");
            }

            Map<Integer, ExerciseResponseDTO> responses;
            try {
                responses = exerciseMapper.toResponses(session.getPresentation(), submission);
            } catch (BusinessException | IllegalArgumentException failure) {
                throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                        "The submitted answers do not match this exercise.");
            }

            // Claim after validation so a learner can correct an invalid submission.
            if (!exerciseSessions.claim(session)) {
                throw unavailableExerciseSession();
            }
            IUC11ExerciseAttemptBO attempt = session.getAttempt();
            for (Map.Entry<Integer, ExerciseResponseDTO> response : responses.entrySet()) {
                attempt.saveResponse(response.getKey(), response.getValue());
            }
            attempt.requestSubmission();
            UC12ResultsDTO result = exerciseResults.prepareResults(attempt.confirmSubmission());
            return Objects.requireNonNull(result, "exercise result");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.WARNING, "Could not submit an exercise for chapter " + chapterId);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not complete the submission. Start a new exercise if needed.");
        }
    }

    private RemoteBusinessException unavailableExerciseSession() {
        return new RemoteBusinessException(RemoteFailureTypeEnum.CONFLICT,
                "This exercise has expired or was already submitted. Start a new exercise.");
    }

    private <T> T loadChapter(int chapterId, Supplier<T> action)
            throws RemoteBusinessException {
        T result = readChapterData(chapterId, action);
        if (result == null) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The requested chapter is unavailable.");
        }
        return result;
    }

    private <T> T readChapterData(int chapterId, Supplier<T> action)
            throws RemoteBusinessException {
        if (chapterId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "The chapter ID must be positive.");
        }

        return readFromBusiness("chapter", chapterId, action);
    }

    private void requirePositiveQuestionId(int questionId) throws RemoteBusinessException {
        if (questionId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive question ID is required.");
        }
    }

    private <T> T loadQuestion(int questionId, Supplier<T> action)
            throws RemoteBusinessException {
        requirePositiveQuestionId(questionId);
        T result = readFromBusiness("question", questionId, action);
        if (result == null) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The requested question is unavailable.");
        }
        return result;
    }

    private <T> T readFromBusiness(String subject, int id, Supplier<T> action)
            throws RemoteBusinessException {
        try {
            return action.get();
        } catch (BusinessException failure) {
            LOGGER.log(Level.FINE, subject + " read rejected for ID " + id, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The requested " + subject + " data is unavailable.");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.SEVERE, subject + " read failed for ID " + id, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not read the requested " + subject + " data.");
        }
    }

    private int requireMcqChapterId(UC5MultipleChoiceQuestionDTO question)
            throws RemoteBusinessException {
        if (question == null || question.getChapterId() <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "An MCQ with a positive chapter ID is required.");
        }
        return question.getChapterId();
    }

    private void requireComponentIds(int chapterId, int componentId)
            throws RemoteBusinessException {
        if (chapterId <= 0 || componentId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "Positive chapter and component IDs are required.");
        }
    }

    private void requirePositiveChapterId(int chapterId) throws RemoteBusinessException {
        if (chapterId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive chapter ID is required.");
        }
    }

    private void requireGlossaryEntryIds(int chapterId, int entryId)
            throws RemoteBusinessException {
        requirePositiveChapterId(chapterId);
        if (entryId <= 0) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                    "A positive glossary entry ID is required.");
        }
    }

    private void writeChapterChange(int chapterId, String expectedRevision,
            String subject, Runnable write) throws RemoteBusinessException {
        long revision = parseRevision(expectedRevision);
        boolean saved;
        try {
            saved = chapterWrite.run(chapterId, revision, write);
        } catch (BusinessException failure) {
            LOGGER.log(Level.FINE, subject + " change rejected for chapter " + chapterId, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.BUSINESS,
                    "The " + subject + " change was rejected. Check the input and try again.");
        } catch (RuntimeException failure) {
            LOGGER.log(Level.SEVERE, subject + " change failed for chapter " + chapterId, failure);
            throw new RemoteBusinessException(RemoteFailureTypeEnum.SERVER,
                    "The server could not complete the " + subject + " change.");
        }

        if (!saved) {
            throw new RemoteBusinessException(RemoteFailureTypeEnum.CONFLICT,
                    "The chapter changed after it was loaded. Reload it and try again.");
        }
    }

    private long parseRevision(String expectedRevision) throws RemoteBusinessException {
        try {
            long revision = Long.parseLong(expectedRevision);
            if (revision > 0) {
                return revision;
            }
        } catch (NumberFormatException ignored) {
            // Invalid or missing revision.
        }
        throw new RemoteBusinessException(RemoteFailureTypeEnum.VALIDATION,
                "A valid chapter revision is required.");
    }

    @FunctionalInterface
    interface ChapterRenamer {
        boolean rename(int chapterId, String title, long expectedRevision);
    }

    @FunctionalInterface
    interface ChapterDeleter {
        boolean delete(int chapterId, long expectedRevision);
    }

    @FunctionalInterface
    interface ChapterWrite {
        boolean run(int chapterId, long expectedRevision, Runnable write);
    }

}
