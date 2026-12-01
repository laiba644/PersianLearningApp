package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;

/** UC-02 persistence contract: selected component types and their order. */
public interface IUC2ComponentDAO {
    List<UC2ChapterComponentDTO> findComponentsByChapterId(int chapterId);
    void replaceStructure(int chapterId, List<UC2ChapterComponentDTO> components);
}
