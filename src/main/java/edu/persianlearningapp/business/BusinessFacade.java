package edu.persianlearningapp.business;
import java.util.List;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observer;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.LearningMode;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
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
public class BusinessFacade implements IBusinessFacade {
    private final IUC1ChapterBO chapterBO;
    private final IUC2StructureBO structureBO;
    private final IUC3ContentBO contentBO;
    private final IUC4GlossaryBO glossaryBO;
    private final IExerciseConfigurationBO exerciseConfigurationBO;
    private final IQuestionOrderBO questionOrderBO;
    private final IUC5MultipleChoiceBO mcqBO;
    private final IUC7SentenceCompletionBO sentenceCompletionBO;
    private final IUC8TranslationBO translationBO;
    private final IUC6VocabularyMatchingBO vocabularyMatchingBO;
    private final IUC10ChapterReadingBO chapterReadingBO;
    private final IUC11ExerciseLoadingBO exerciseLoadingBO;
    private final IUC9PersianTypingBO persianTypingBO;

    public BusinessFacade(IDALFacade dal, LearningEventSource events) {
        this.chapterBO = new UC1ChapterBO(dal, events);
        this.structureBO = new UC2StructureBO(dal);
        this.contentBO = new UC3ContentBO(dal);
        this.glossaryBO = new UC4GlossaryBO(dal);
        this.exerciseConfigurationBO = new ExerciseConfigurationBO(dal);
        this.questionOrderBO = new QuestionOrderBO(dal);
        this.mcqBO = new UC5MultipleChoiceBO(dal, dal);
        this.sentenceCompletionBO = new UC7SentenceCompletionBO(dal);
        this.translationBO = new UC8TranslationBO(dal);
        this.vocabularyMatchingBO = new UC6VocabularyMatchingBO(dal);
        this.chapterReadingBO = new UC10ChapterReadingBO(dal);
        this.exerciseLoadingBO = new UC11ExerciseLoadingBO(dal);
        this.persianTypingBO = new UC9PersianTypingBO(dal);
    }

    @Override
    public int createChapter(String title) {
        return chapterBO.createChapter(title);
    }

    @Override
    public List<UC1ChapterDTO> listChapters() {
        return chapterBO.listChapters();
    }

    @Override
    public UC1ChapterDTO getChapter(int chapterId) {
        return chapterBO.getChapter(chapterId);
    }

    @Override
    public UC10ChapterReadingDTO readChapter(int chapterId) {
        return chapterReadingBO.readChapter(chapterId);
    }

    @Override
    public void renameChapter(int chapterId, String title) {
        chapterBO.renameChapter(chapterId, title);
    }

    @Override
    public void deleteChapter(int chapterId, boolean confirmed) {
        chapterBO.deleteChapter(chapterId, confirmed);
    }

    @Override
    public List<UC2ChapterComponentDTO> getStructure(int chapterId) {
        return structureBO.getStructure(chapterId);
    }

    @Override
    public void saveStructure(int chapterId, List<UC2ChapterComponentDTO> components) {
        structureBO.saveStructure(chapterId, components);
    }

    @Override
    public List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId) {
        return contentBO.listConfiguredComponents(chapterId);
    }

    @Override
    public UC3ComponentContentDTO getContent(int chapterId, int componentId) {
        return contentBO.getContent(chapterId, componentId);
    }

    @Override
    public void saveContent(int chapterId, int componentId, String persian, String urdu) {
        contentBO.saveContent(chapterId, componentId, persian, urdu);
    }

    @Override
    public void removeContent(int chapterId, int componentId) {
        contentBO.removeContent(chapterId, componentId);
    }

    @Override
    public int addEntry(int chapterId, String persianWord, String urduMeaning) {
        return glossaryBO.addEntry(chapterId, persianWord, urduMeaning);
    }

    @Override
    public void editEntry(int chapterId, int entryId, String persianWord, String urduMeaning) {
        glossaryBO.editEntry(chapterId, entryId, persianWord, urduMeaning);
    }

    @Override
    public void deleteEntry(int chapterId, int entryId, boolean confirmed) {
        glossaryBO.deleteEntry(chapterId, entryId, confirmed);
    }

    @Override
    public List<UC4GlossaryEntryDTO> listForAdmin(int chapterId) {
        return glossaryBO.listForAdmin(chapterId);
    }

    @Override
    public List<UC4GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode) {
        return glossaryBO.listForLearner(chapterId, mode);
    }
    @Override
    public ExerciseConfigurationDTO getExerciseConfiguration(int chapterId) {
        return exerciseConfigurationBO.getConfiguration(chapterId);
    }

    @Override
    public void saveExerciseConfiguration(ExerciseConfigurationDTO configuration) {
        exerciseConfigurationBO.saveConfiguration(configuration);
    }

    @Override
    public List<Integer> getQuestionOrder(int chapterId) {
        return questionOrderBO.getQuestionOrder(chapterId);
    }

    @Override
    public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
        questionOrderBO.saveQuestionOrder(chapterId, questionIds);
    }
    @Override
    public List<UC6VocabularyMatchingQuestionDTO> listVocabularyMatchingQuestions(int chapterId) {
        return vocabularyMatchingBO.listQuestions(chapterId);
    }

    @Override
    public UC6VocabularyMatchingQuestionDTO getVocabularyMatchingQuestion(int chapterId, int questionId) {
        return vocabularyMatchingBO.getQuestion(chapterId, questionId);
    }

    @Override
    public int addVocabularyMatchingQuestion(int chapterId, String prompt, List<UC6MatchingPairDTO> pairs) {
        return vocabularyMatchingBO.addQuestion(chapterId, prompt, pairs);
    }

    @Override
    public void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPairDTO> pairs) {
        vocabularyMatchingBO.editQuestion(chapterId, questionId, prompt, pairs);
    }

    @Override
    public void deleteVocabularyMatchingQuestion(int chapterId, int questionId, boolean confirmed) {
        vocabularyMatchingBO.deleteQuestion(chapterId, questionId, confirmed);
    }

    @Override
    public void addObserver(Observer observer) {
        glossaryBO.getEventSource().addObserver(observer);
    }

    @Override
    public void removeObserver(Observer observer) {
        glossaryBO.getEventSource().removeObserver(observer);
    }

    @Override
    public boolean isSentenceCompletionEnabled(int chapterId) {
        return sentenceCompletionBO.isSentenceCompletionEnabled(chapterId);
    }

    @Override
    public List<UC7SentenceCompletionQuestionDTO> listSentenceCompletionQuestions(int chapterId) {
        return sentenceCompletionBO.listQuestions(chapterId);
    }

    @Override
    public UC7SentenceCompletionQuestionDTO getSentenceCompletionQuestion(int questionId) {
        return sentenceCompletionBO.getQuestion(questionId);
    }

    @Override
    public int addSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question) {
        return sentenceCompletionBO.addQuestion(question);
    }

    @Override
    public void updateSentenceCompletionQuestion(UC7SentenceCompletionQuestionDTO question) {
        sentenceCompletionBO.updateQuestion(question);
    }

    @Override
    public void deleteSentenceCompletionQuestion(int chapterId, int questionId, boolean confirmed) {
        sentenceCompletionBO.deleteQuestion(chapterId, questionId, confirmed);
    }

    @Override
    public boolean isTranslationEnabled(int chapterId) {
        return translationBO.isTranslationEnabled(chapterId);
    }

    @Override
    public List<UC8TranslationQuestionDTO> listTranslationQuestions(int chapterId) {
        return translationBO.listQuestions(chapterId);
    }

    @Override
    public UC8TranslationQuestionDTO getTranslationQuestion(int questionId) {
        return translationBO.getQuestion(questionId);
    }

    @Override
    public int addTranslationQuestion(UC8TranslationQuestionDTO question) {
        return translationBO.addQuestion(question);
    }

    @Override
    public void updateTranslationQuestion(UC8TranslationQuestionDTO question) {
        translationBO.updateQuestion(question);
    }

    @Override
    public void deleteTranslationQuestion(int chapterId, int questionId, boolean confirmed) {
        translationBO.deleteQuestion(chapterId, questionId, confirmed);
    }

    @Override
    public boolean isPersianTypingEnabled(int chapterId) {
        return persianTypingBO.isPersianTypingEnabled(chapterId);
    }

    @Override
    public List<UC9PersianTypingQuestionDTO> listPersianTypingQuestions(int chapterId) {
        return persianTypingBO.listQuestions(chapterId);
    }

    @Override
    public UC9PersianTypingQuestionDTO getPersianTypingQuestion(int chapterId, int questionId) {
        return persianTypingBO.getQuestion(chapterId, questionId);
    }

    @Override
    public int addPersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        return persianTypingBO.addQuestion(question);
    }

    @Override
    public void updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        persianTypingBO.updateQuestion(question);
    }

    @Override
    public void deletePersianTypingQuestion(int chapterId, int questionId, boolean confirmed) {
        persianTypingBO.deleteQuestion(chapterId, questionId, confirmed);
    }

    @Override
    public int createMCQ(UC5MultipleChoiceQuestionDTO question) {
        return mcqBO.createQuestion(question);
    }

    @Override
    public List<UC5MultipleChoiceQuestionDTO> listMCQs(int chapterId) {
        return mcqBO.listQuestions(chapterId);
    }

    @Override
    public UC5MultipleChoiceQuestionDTO getMCQ(int chapterId, int questionId) {
        return mcqBO.getQuestion(chapterId, questionId);
    }

    @Override
    public void updateMCQ(UC5MultipleChoiceQuestionDTO question) {
        mcqBO.updateQuestion(question);
    }

    @Override
    public void deleteMCQ(int chapterId, int questionId, boolean confirmed) {
        mcqBO.deleteQuestion(chapterId, questionId, confirmed);
    }
    
    @Override
    public IUC11ExerciseAttemptBO startExercise(int chapterId) {

        if (exerciseLoadingBO == null) {
            throw new BusinessException(
                    "مشق کی سہولت دستیاب نہیں ہے۔");
        }

        return exerciseLoadingBO.startExercise(chapterId);
    }
}
