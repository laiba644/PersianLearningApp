package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.UC6MatchingPair;
import edu.persianlearningapp.DTO.UC6VocabularyMatchingQuestion;
import edu.persianlearningapp.DTO.ChapterComponentDTO;
import edu.persianlearningapp.DTO.ComponentContentDTO;
import edu.persianlearningapp.DTO.GlossaryEntryDTO;
import edu.persianlearningapp.DTO.LearningMode;
import edu.persianlearningapp.DTO.ExerciseConfiguration;
import java.util.List;
import edu.persianlearningapp.observer.Observer;
public class BusinessFacade implements IBusinessFacade {
    private final ChapterBO chapterBO;
    private final StructureBO structureBO;
    private final ContentBO contentBO;
    private final GlossaryBO glossaryBO;
    private final ExerciseConfigurationBO exerciseConfigurationBO;
    private final QuestionOrderBO questionOrderBO;
    private final UC6VocabularyMatchingBO vocabularyMatchingBO;
    public BusinessFacade(ChapterBO chapterBO, StructureBO structureBO, ContentBO contentBO, GlossaryBO glossaryBO, ExerciseConfigurationBO exerciseConfigurationBO, QuestionOrderBO questionOrderBO, UC6VocabularyMatchingBO vocabularyMatchingBO) {
        this.chapterBO = chapterBO;
        this.structureBO = structureBO;
        this.contentBO = contentBO;
        this.glossaryBO = glossaryBO;
        this.exerciseConfigurationBO = exerciseConfigurationBO;
        this.questionOrderBO = questionOrderBO;
        this.vocabularyMatchingBO = vocabularyMatchingBO;
    }

    @Override
    public int createChapter(String title) {
        return chapterBO.createChapter(title);
    }

    @Override
    public List<ChapterDTO> listChapters() {
        return chapterBO.listChapters();
    }

    @Override
    public ChapterDTO getChapter(int chapterId) {
        return chapterBO.getChapter(chapterId);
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
    public List<ChapterComponentDTO> getStructure(int chapterId) {
        return structureBO.getStructure(chapterId);
    }

    @Override
    public void saveStructure(int chapterId, List<ChapterComponentDTO> components) {
        structureBO.saveStructure(chapterId, components);
    }

    @Override
    public List<ChapterComponentDTO> listConfiguredComponents(int chapterId) {
        return contentBO.listConfiguredComponents(chapterId);
    }

    @Override
    public ComponentContentDTO getContent(int chapterId, int componentId) {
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
    public List<GlossaryEntryDTO> listForAdmin(int chapterId) {
        return glossaryBO.listForAdmin(chapterId);
    }

    @Override
    public List<GlossaryEntryDTO> listForLearner(int chapterId, LearningMode mode) {
        return glossaryBO.listForLearner(chapterId, mode);
    }
    @Override
    public ExerciseConfiguration getExerciseConfiguration(int chapterId) {
        return exerciseConfigurationBO.getConfiguration(chapterId);
    }

    @Override
    public void saveExerciseConfiguration(ExerciseConfiguration configuration) {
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
    public List<UC6VocabularyMatchingQuestion> listVocabularyMatchingQuestions(int chapterId) {
        return vocabularyMatchingBO.listQuestions(chapterId);
    }

    @Override
    public UC6VocabularyMatchingQuestion getVocabularyMatchingQuestion(int chapterId, int questionId) {
        return vocabularyMatchingBO.getQuestion(chapterId, questionId);
    }

    @Override
    public int addVocabularyMatchingQuestion(int chapterId, String prompt, List<UC6MatchingPair> pairs) {
        return vocabularyMatchingBO.addQuestion(chapterId, prompt, pairs);
    }

    @Override
    public void editVocabularyMatchingQuestion(int chapterId, int questionId, String prompt, List<UC6MatchingPair> pairs) {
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
}

