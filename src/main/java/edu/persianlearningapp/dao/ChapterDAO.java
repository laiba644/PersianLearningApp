package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.Chapter;

public interface ChapterDAO {
    int insert(Chapter chapter);
    List<Chapter> findAll();
    Chapter findById(int chapterId);
    boolean updateTitle(int chapterId, String title);
    boolean deleteById(int chapterId);
    boolean existsByTitleExceptId(String title, int excludedChapterId);
}
