
package edu.persianlearningapp.business;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;

class UC8FakeFacadeStub extends StubDALFacade {

    private final Map<Integer, UC1ChapterDTO> chapters =
            new HashMap<Integer, UC1ChapterDTO>();

    private final Map<Integer, UC8TranslationQuestionDTO> questions =
            new HashMap<Integer, UC8TranslationQuestionDTO>();

    private final Map<Integer, ExerciseConfigurationDTO> configurations =
            new HashMap<Integer, ExerciseConfigurationDTO>();

    private int nextQuestionId = 1;

    int insertCalls = 0;
    int updateCalls = 0;
    int deleteCalls = 0;

    boolean forceUpdateFailure = false;
    boolean forceDeleteFailure = false;

    void addChapter(int id, String title) {
        chapters.put(id, new UC1ChapterDTO(id, title));
        configurations.put(id, new ExerciseConfigurationDTO(id));
    }

    void enableTranslation(int chapterId) {
        ExerciseConfigurationDTO configuration =
                configurations.get(chapterId);

        if (configuration != null) {
            configuration.addExerciseType(
                    ExerciseTypeEnum.TRANSLATION);
        }
    }

    @Override
    public UC1ChapterDTO findById(int chapterId) {
        return chapters.get(chapterId);
    }

    @Override
    public ExerciseConfigurationDTO findExerciseConfiguration(int chapterId) {
        return configurations.get(chapterId);
    }

    @Override
    public List<UC8TranslationQuestionDTO> findTranslationsByChapterId(
            int chapterId) {

        List<UC8TranslationQuestionDTO> result =
                new ArrayList<UC8TranslationQuestionDTO>();

        for (UC8TranslationQuestionDTO question : questions.values()) {
            if (question.getChapterId() == chapterId) {
                result.add(question);
            }
        }

        result.sort(java.util.Comparator.comparingInt(UC8TranslationQuestionDTO::getDisplayOrder));
        return result;
    }

    @Override
    public UC8TranslationQuestionDTO findTranslationById(
            int questionId) {

        return questions.get(questionId);
    }

    @Override
    public int insertTranslation(UC8TranslationQuestionDTO question) {
        insertCalls++;

        int id = nextQuestionId++;
        question.setQuestionId(id);
        questions.put(id, question);

        return id;
    }


    @Override
    public boolean updateTranslation(UC8TranslationQuestionDTO question) {
        updateCalls++;

        if (forceUpdateFailure) {
            return false;
        }

        if (!questions.containsKey(question.getQuestionId())) {
            return false;
        }

        questions.put(question.getQuestionId(), question);
        return true;
    }


    @Override
    public boolean deleteTranslation(
            int chapterId, int questionId) {

        deleteCalls++;

        if (forceDeleteFailure) {
            return false;
        }

        UC8TranslationQuestionDTO question =
                questions.get(questionId);

        if (question == null || question.getChapterId() != chapterId) {
            return false;
        }

        questions.remove(questionId);
        return true;
    }

}

