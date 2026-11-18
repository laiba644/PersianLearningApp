package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.GlossaryEntry;

public interface GlossaryDAO {
    List<GlossaryEntry> findGlossaryByChapterId(int chapterId);
    int insert(GlossaryEntry entry);
    boolean update(GlossaryEntry entry);
    boolean delete(int chapterId, int entryId);
}
