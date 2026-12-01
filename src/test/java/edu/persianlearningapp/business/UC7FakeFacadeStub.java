
package edu.persianlearningapp.business;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;

class UC7FakeFacadeStub extends StubDALFacade {

    private final Map<Integer, UC1ChapterDTO> chapters =
            new HashMap<Integer, UC1ChapterDTO>();

    private final Map<Integer, UC7SentenceCompletionQuestionDTO> questions =
            new HashMap<Integer, UC7SentenceCompletionQuestionDTO>();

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

    void enableSentenceCompletion(int chapterId) {
        ExerciseConfigurationDTO configuration =
                configurations.get(chapterId);

        if (configuration != null) {
            configuration.addExerciseType(
                    ExerciseTypeEnum.SENTENCE_COMPLETION);
        }
    }

    void addExistingQuestion(
            UC7SentenceCompletionQuestionDTO question) {

        questions.put(question.getQuestionId(), question);

        if (question.getQuestionId() >= nextQuestionId) {
            nextQuestionId = question.getQuestionId() + 1;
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
    public List<UC7SentenceCompletionQuestionDTO> findByChapterId(
            int chapterId) {

        List<UC7SentenceCompletionQuestionDTO> result =
                new ArrayList<UC7SentenceCompletionQuestionDTO>();

        for (UC7SentenceCompletionQuestionDTO question : questions.values()) {
            if (question.getChapterId() == chapterId) {
                result.add(question);
            }
        }

        return result;
    }

    @Override
    public UC7SentenceCompletionQuestionDTO findSentenceCompletionById(
            int questionId) {

        return questions.get(questionId);
    }

    @Override
    public int insert(UC7SentenceCompletionQuestionDTO question) {
        insertCalls++;

        int id = nextQuestionId++;
        question.setQuestionId(id);
        questions.put(id, question);

        return id;
    }

    
    @Override
    public boolean update(UC7SentenceCompletionQuestionDTO question) {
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
    public boolean deleteSentenceCompletion(
            int chapterId, int questionId) {

        deleteCalls++;

        if (forceDeleteFailure) {
            return false;
        }

        UC7SentenceCompletionQuestionDTO question =
                questions.get(questionId);

        if (question == null || question.getChapterId() != chapterId) {
            return false;
        }

        questions.remove(questionId);
        return true;
    }
    
    void removeExerciseConfiguration(int chapterId) {
        configurations.remove(chapterId);
    }
}
