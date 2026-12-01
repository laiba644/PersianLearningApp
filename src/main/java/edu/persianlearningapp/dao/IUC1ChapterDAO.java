package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

public interface IUC1ChapterDAO {
    int insert(UC1ChapterDTO chapter);
    List<UC1ChapterDTO> findAll();
    UC1ChapterDTO findById(int chapterId);
    boolean updateTitle(int chapterId, String title);
    boolean deleteById(int chapterId);
    boolean existsByTitleExceptId(String title, int excludedChapterId);
}
