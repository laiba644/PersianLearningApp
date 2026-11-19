package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.ChapterDTO;

public interface ChapterDAO {
    int insert(ChapterDTO chapter);
    List<ChapterDTO> findAll();
    ChapterDTO findById(int chapterId);
    boolean updateTitle(int chapterId, String title);
    boolean deleteById(int chapterId);
    boolean existsByTitleExceptId(String title, int excludedChapterId);
}
