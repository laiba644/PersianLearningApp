package edu.persianlearningapp.dao.mysql;

import edu.persianlearningapp.DTO.*;
import edu.persianlearningapp.dao.*;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;
import edu.persianlearningapp.shared.DTO.UC5MultipleChoiceQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC6VocabularyMatchingQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

import java.util.List;

public class DALFacade implements IDALFacade, IUC11PersianTypingReadDAO {
    private final IUC1ChapterDAO chapters;
    private final IUC2ComponentDAO components;
    private final IUC3ComponentContentDAO content;
    private final IUC4GlossaryDAO glossary;
    private final IExerciseConfigurationDAO configuration;
    private final IQuestionOrderDAO questionOrder;
    private final IUC5MultipleChoiceDAO mcq;
    private final IUC7SentenceCompletionDAO sentenceCompletion;
    private final IUC8TranslationDAO translation;
    private final IUC6VocabularyMatchingDAO vocabularyMatching;
    private final IUC9PersianTypingDAO persianTyping;

    public DALFacade(IUC1ChapterDAO chapters, IUC2ComponentDAO components,
            IUC3ComponentContentDAO content, IUC4GlossaryDAO glossary,
            IExerciseConfigurationDAO configuration, IQuestionOrderDAO questionOrder,
            IUC5MultipleChoiceDAO mcq, IUC7SentenceCompletionDAO sentenceCompletion,
            IUC8TranslationDAO translation, IUC6VocabularyMatchingDAO vocabularyMatching) {
        this(chapters, components, content, glossary, configuration, questionOrder, mcq,
                sentenceCompletion, translation, vocabularyMatching, null);
    }

    public DALFacade(IUC1ChapterDAO chapters, IUC2ComponentDAO components,
            IUC3ComponentContentDAO content, IUC4GlossaryDAO glossary,
            IExerciseConfigurationDAO configuration, IQuestionOrderDAO questionOrder,
            IUC5MultipleChoiceDAO mcq, IUC7SentenceCompletionDAO sentenceCompletion,
            IUC8TranslationDAO translation, IUC6VocabularyMatchingDAO vocabularyMatching,
            IUC9PersianTypingDAO persianTyping) {
        this.chapters = chapters;
        this.components = components;
        this.content = content;
        this.glossary = glossary;
        this.configuration = configuration;
        this.questionOrder = questionOrder;

        this.vocabularyMatching = vocabularyMatching;

        this.mcq = mcq;
        this.sentenceCompletion = sentenceCompletion;
        this.translation = translation;
        this.persianTyping = persianTyping;
    }
    public int insert(UC1ChapterDTO value) { 
    	return chapters.insert(value);
    	}
    public List<UC1ChapterDTO> findAll() { 
    	return chapters.findAll();
    	}
    public UC1ChapterDTO findById(int id) {
    	return chapters.findById(id); 
    	}
    public boolean updateTitle(int id, String title) {
    	return chapters.updateTitle(id, title); 
    	}
    public boolean deleteById(int id) { 
    	return chapters.deleteById(id);
    	}
    public List<UC2ChapterComponentDTO> findComponentsByChapterId(int id) { 
    	return components.findComponentsByChapterId(id); 
    	}
    public void replaceStructure(int id, List<UC2ChapterComponentDTO> values) { 
    	components.replaceStructure(id, values); 
    	}
    public UC3ComponentContentDTO findContent(int chapterId, int componentId) { 
    	return content.findContent(chapterId, componentId);
    	}
    public boolean saveContent(int chapterId, int componentId, String persian, String urdu) { 
    	return content.saveContent(chapterId, componentId, persian, urdu);
    	}
    public boolean deleteContent(int chapterId, int componentId) {
    	return content.deleteContent(chapterId, componentId); 
    	}
    public List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int id) { 
    	return glossary.findGlossaryByChapterId(id);
    	}
    public int insert(UC4GlossaryEntryDTO value) { 
    	return glossary.insert(value); 
    	}
    public boolean update(UC4GlossaryEntryDTO value) {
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
    public ExerciseConfigurationDTO findExerciseConfiguration(int chapterId) {
        return configuration.findExerciseConfiguration(chapterId);
    }
    @Override
    public void saveExerciseConfiguration(ExerciseConfigurationDTO value) {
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
    public List<UC6VocabularyMatchingQuestionDTO> findVocabularyMatchingByChapterId(int chapterId) {
        return vocabularyMatching.findVocabularyMatchingByChapterId(chapterId);
    }

    @Override
    public UC6VocabularyMatchingQuestionDTO findVocabularyMatchingById(int chapterId, int questionId) {
        return vocabularyMatching.findVocabularyMatchingById(chapterId, questionId);
    }

    @Override
    public int insertVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
        return vocabularyMatching.insertVocabularyMatching(question);
    }

    @Override
    public boolean updateVocabularyMatching(UC6VocabularyMatchingQuestionDTO question) {
        return vocabularyMatching.updateVocabularyMatching(question);
    }

    @Override
    public boolean deleteVocabularyMatching(int chapterId, int questionId) {
        return vocabularyMatching.deleteVocabularyMatching(chapterId, questionId);
    }

    @Override
    public int insertQuestion(UC5MultipleChoiceQuestionDTO question) {
        return mcq.insertQuestion(question);
    }

    @Override
    public List<UC5MultipleChoiceQuestionDTO> findQuestionsByChapterId(int chapterId) {
        return mcq.findQuestionsByChapterId(chapterId);
    }

    @Override
    public UC5MultipleChoiceQuestionDTO findQuestionById(int chapterId, int questionId) {
        return mcq.findQuestionById(chapterId, questionId);
    }

    @Override
    public boolean updateQuestion(UC5MultipleChoiceQuestionDTO question) {
        return mcq.updateQuestion(question);
    }

    @Override
    public boolean deleteQuestion(int chapterId, int questionId) {
        return mcq.deleteQuestion(chapterId, questionId);
    }

    @Override
    public List<UC7SentenceCompletionQuestionDTO> findByChapterId(int chapterId) {
        return sentenceCompletion.findByChapterId(chapterId);
    }

    @Override
    public UC7SentenceCompletionQuestionDTO findSentenceCompletionById(int questionId) {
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

    @Override
    public List<UC9PersianTypingQuestionDTO> findPersianTypingQuestionsByChapterId(int chapterId) {
        return requirePersianTypingDAO().findPersianTypingQuestionsByChapterId(chapterId);
    }

    @Override
    public UC9PersianTypingQuestionDTO findPersianTypingQuestionById(int chapterId, int questionId) {
        return requirePersianTypingDAO().findPersianTypingQuestionById(chapterId, questionId);
    }

    @Override
    public int insertPersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        return requirePersianTypingDAO().insertPersianTypingQuestion(question);
    }

    @Override
    public boolean updatePersianTypingQuestion(UC9PersianTypingQuestionDTO question) {
        return requirePersianTypingDAO().updatePersianTypingQuestion(question);
    }

    @Override
    public boolean deletePersianTypingQuestion(int chapterId, int questionId) {
        return requirePersianTypingDAO().deletePersianTypingQuestion(chapterId, questionId);
    }

    @Override
    public List<UC11PersianTypingReadDTO> findPersianTypingByChapterId(int chapterId) {
        return requirePersianTypingDAO().findPersianTypingByChapterId(chapterId);
    }

    private IUC9PersianTypingDAO requirePersianTypingDAO() {
        if (persianTyping == null) {
            throw new DataAccessException("Persian typing DAO integration is not available.", null);
        }
        return persianTyping;
    }

    }


