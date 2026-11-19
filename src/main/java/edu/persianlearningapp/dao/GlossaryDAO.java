package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.GlossaryEntryDTO;

public interface GlossaryDAO {
    List<GlossaryEntryDTO> findGlossaryByChapterId(int chapterId);
    int insert(GlossaryEntryDTO entry);
    boolean update(GlossaryEntryDTO entry);
    boolean delete(int chapterId, int entryId);
}
