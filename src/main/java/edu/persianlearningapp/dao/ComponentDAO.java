package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.ChapterComponentDTO;

/** UC-02 persistence contract: selected component types and their order. */
public interface ComponentDAO {
    List<ChapterComponentDTO> findComponentsByChapterId(int chapterId);
    void replaceStructure(int chapterId, List<ChapterComponentDTO> components);
}
