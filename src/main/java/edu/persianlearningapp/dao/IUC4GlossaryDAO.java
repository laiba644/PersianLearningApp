package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

public interface IUC4GlossaryDAO {
    List<UC4GlossaryEntryDTO> findGlossaryByChapterId(int chapterId);
    int insert(UC4GlossaryEntryDTO entry);
    boolean update(UC4GlossaryEntryDTO entry);
    boolean delete(int chapterId, int entryId);
}
