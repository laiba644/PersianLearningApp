package edu.persianlearningapp.business;
import edu.persianlearningapp.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.DTO.UC6MatchingPairDTO;
import edu.persianlearningapp.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.DTO.LearningMode;
import edu.persianlearningapp.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.DTO.UC8TranslationQuestionDTO;
import java.util.List;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.observer.LearningEventSource;
import edu.persianlearningapp.observer.Observer;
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

public BusinessFacade(IDALFacade dal, LearningEventSource events) {
    this(new UC1ChapterBO(dal, events), new UC2StructureBO(dal),
            new UC3ContentBO(dal), new UC4GlossaryBO(dal),
            new ExerciseConfigurationBO(dal), new QuestionOrderBO(dal),
            new UC5MultipleChoiceBO(dal, dal), new UC7SentenceCompletionBO(dal),
            new UC8TranslationBO(dal), new UC6VocabularyMatchingBO(dal),
            new UC10ChapterReadingBO(dal), new UC11ExerciseLoadingBO(dal));
}

public BusinessFacade(IUC1ChapterBO chapterBO, IUC2StructureBO structureBO,
        IUC3ContentBO contentBO, IUC4GlossaryBO glossaryBO,
        IExerciseConfigurationBO exerciseConfigurationBO,
        IQuestionOrderBO questionOrderBO, IUC5MultipleChoiceBO mcqBO,
        IUC7SentenceCompletionBO sentenceCompletionBO,
        IUC8TranslationBO translationBO,
        IUC6VocabularyMatchingBO vocabularyMatchingBO,
        IUC10ChapterReadingBO chapterReadingBO) {

    this(chapterBO, structureBO, contentBO, glossaryBO,
            exerciseConfigurationBO, questionOrderBO, mcqBO,
            sentenceCompletionBO, translationBO, vocabularyMatchingBO,
            chapterReadingBO, null);
}

public BusinessFacade(IUC1ChapterBO chapterBO, IUC2StructureBO structureBO,
        IUC3ContentBO contentBO, IUC4GlossaryBO glossaryBO,
        IExerciseConfigurationBO exerciseConfigurationBO,
        IQuestionOrderBO questionOrderBO, IUC5MultipleChoiceBO mcqBO,
        IUC7SentenceCompletionBO sentenceCompletionBO,
        IUC8TranslationBO translationBO,
        IUC6VocabularyMatchingBO vocabularyMatchingBO,
        IUC10ChapterReadingBO chapterReadingBO,
        IUC11ExerciseLoadingBO exerciseLoadingBO) {

    this.chapterBO = chapterBO;
    this.structureBO = structureBO;
    this.contentBO = contentBO;
    this.glossaryBO = glossaryBO;
    this.exerciseConfigurationBO = exerciseConfigurationBO;
    this.questionOrderBO = questionOrderBO;
    this.sentenceCompletionBO = sentenceCompletionBO;
    this.translationBO = translationBO;
    this.mcqBO = mcqBO;
    this.vocabularyMatchingBO = vocabularyMatchingBO;
    this.chapterReadingBO = chapterReadingBO;
    this.exerciseLoadingBO = exerciseLoadingBO;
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
