package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.DTO.*;
import edu.persianlearningapp.dao.*;

import java.util.List;

public class DALFacade implements IDALFacade {
    private final ChapterDAO chapters;
    private final ComponentDAO components;
    private final ComponentContentDAO content;
    private final GlossaryDAO glossary;
    private final IExerciseConfigurationDAO configuration;
    private final IQuestionOrderDAO questionOrder;
    private final UC7SentenceCompletionDAO sentenceCompletion;
    private final IUC8TranslationDAO translation;

    public DALFacade(ChapterDAO chapters, ComponentDAO components, ComponentContentDAO content, GlossaryDAO glossary, IExerciseConfigurationDAO configuration, IQuestionOrderDAO questionOrder, UC7SentenceCompletionDAO sentenceCompletion,
                     IUC8TranslationDAO translation) {
        this.chapters = chapters;
        this.components = components;
        this.content = content;
        this.glossary = glossary;
        this.configuration = configuration;
        this.questionOrder = questionOrder;
        this.sentenceCompletion = sentenceCompletion;
        this.translation = translation;
    }
    public int insert(ChapterDTO value) { 
    	return chapters.insert(value);
    	}
    public List<ChapterDTO> findAll() { 
    	return chapters.findAll();
    	}
    public ChapterDTO findById(int id) {
    	return chapters.findById(id); 
    	}
    public boolean updateTitle(int id, String title) {
    	return chapters.updateTitle(id, title); 
    	}
    public boolean deleteById(int id) { 
    	return chapters.deleteById(id);
    	}
    public List<ChapterComponentDTO> findComponentsByChapterId(int id) { 
    	return components.findComponentsByChapterId(id); 
    	}
    public void replaceStructure(int id, List<ChapterComponentDTO> values) { 
    	components.replaceStructure(id, values); 
    	}
    public ComponentContentDTO findContent(int chapterId, int componentId) { 
    	return content.findContent(chapterId, componentId);
    	}
    public boolean saveContent(int chapterId, int componentId, String persian, String urdu) { 
    	return content.saveContent(chapterId, componentId, persian, urdu);
    	}
    public boolean deleteContent(int chapterId, int componentId) {
    	return content.deleteContent(chapterId, componentId); 
    	}
    public List<GlossaryEntryDTO> findGlossaryByChapterId(int id) { 
    	return glossary.findGlossaryByChapterId(id);
    	}
    public int insert(GlossaryEntryDTO value) { 
    	return glossary.insert(value); 
    	}
    public boolean update(GlossaryEntryDTO value) {
    	return glossary.update(value);
    	}
    public boolean delete(int chapterId, int entryId) {
    	return glossary.delete(chapterId, entryId);
    	}
    @Override
    public boolean existsByTitleExceptId(
            String title, int excludedChapterId) {

        return chapters.existsByTitleExceptId(title, excludedChapterId);
    }
    @Override
    public ExerciseConfiguration findExerciseConfiguration(int chapterId) {
        return configuration.findExerciseConfiguration(chapterId);
    }
    @Override
    public void saveExerciseConfiguration(ExerciseConfiguration value) {
        configuration.saveExerciseConfiguration(value);
    }
    @Override
    public List<Integer> findQuestionIdsInOrder(int chapterId) {
        return questionOrder.findQuestionIdsInOrder(chapterId);
    }

    @Override
    public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
        questionOrder.saveQuestionOrder(chapterId, questionIds);
    }
    @Override
    public List<UC7SentenceCompletionQuestionDTO> findByChapterId(
            int chapterId) {
        return sentenceCompletion.findByChapterId(chapterId);
    }

    @Override
    public UC7SentenceCompletionQuestionDTO findSentenceCompletionById(
            int questionId) {
        return sentenceCompletion.findSentenceCompletionById(questionId);
    }

    @Override
    public int insert(UC7SentenceCompletionQuestionDTO question) {
        return sentenceCompletion.insert(question);
    }

    @Override
    public boolean update(UC7SentenceCompletionQuestionDTO question) {
        return sentenceCompletion.update(question);
    }

    @Override
    public boolean deleteSentenceCompletion(int chapterId, int questionId) {
        return sentenceCompletion.deleteSentenceCompletion(chapterId, questionId);
    }

    @Override
    public List<UC8TranslationQuestionDTO> findTranslationsByChapterId(int chapterId) {
        return translation.findByChapterId(chapterId);
    }

    @Override
    public UC8TranslationQuestionDTO findTranslationById(int questionId) {
        return translation.findTranslationById(questionId);
    }

    @Override
    public int insertTranslation(UC8TranslationQuestionDTO question) {
        return translation.insert(question);
    }

    @Override
    public boolean updateTranslation(UC8TranslationQuestionDTO question) {
        return translation.update(question);
    }

    @Override
    public boolean deleteTranslation(int chapterId, int questionId) {
        return translation.deleteTranslation(chapterId, questionId);
    }
}
