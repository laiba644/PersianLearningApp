package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.ChapterComponent;

/** UC-02 persistence contract: selected component types and their order. */
public interface ComponentDAO {
    List<ChapterComponent> findComponentsByChapterId(int chapterId);
    void replaceStructure(int chapterId, List<ChapterComponent> components);
}
