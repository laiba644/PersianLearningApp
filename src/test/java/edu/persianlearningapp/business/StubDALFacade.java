package edu.persianlearningapp.business;
import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.ExerciseConfiguration;
import edu.persianlearningapp.DTO.ChapterComponent;
import edu.persianlearningapp.DTO.ComponentContent;
import edu.persianlearningapp.DTO.GlossaryEntry;
import edu.persianlearningapp.dao.IDALFacade;

import java.util.Collections;
import java.util.List;
public class StubDALFacade implements IDALFacade {
    // UC-01
    public int insert(ChapterDTO chapter) { return 1; }
    public List<ChapterDTO> findAll() { return Collections.<ChapterDTO>emptyList(); }
    public ChapterDTO findById(int chapterId) { return null; }
    public boolean updateTitle(int chapterId, String title) { return false; }
    public boolean deleteById(int chapterId) { return false; }
    @Override
    public boolean existsByTitleExceptId(
            String title, int excludedChapterId) {
        return false;
    }
    // UC-02
    public List<ChapterComponent> findComponentsByChapterId(int chapterId) { return Collections.<ChapterComponent>emptyList();
    }
    public void replaceStructure(int chapterId, List<ChapterComponent> components) { }
    // UC-03
    public ComponentContent findContent(int chapterId, int componentId) { return null; 
    }
    public boolean saveContent(int chapterId, int componentId, String persian, String urdu) { return false; 
    }
    public boolean deleteContent(int chapterId, int componentId) { return false; }
    // UC-04
    public List<GlossaryEntry> findGlossaryByChapterId(int chapterId) { return Collections.<GlossaryEntry>emptyList(); 
    }
    public int insert(GlossaryEntry entry) { return 1; }
    public boolean update(GlossaryEntry entry) { return false; }
    public boolean delete(int chapterId, int entryId) { return false;
    }
    //UC-05
    @Override
    public ExerciseConfiguration findExerciseConfiguration(int chapterId) {
        return new ExerciseConfiguration(chapterId);
    }
    @Override
    public void saveExerciseConfiguration(ExerciseConfiguration configuration) {
    }
    @Override
    public List<Integer> findQuestionIdsInOrder(int chapterId) {
        return Collections.<Integer>emptyList();
    }

    @Override
    public void saveQuestionOrder(int chapterId, List<Integer> questionIds) {
    }
}
