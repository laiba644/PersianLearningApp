package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

public interface IUC1ChapterBO {
    int createChapter(String title);
    List<UC1ChapterDTO> listChapters();
    UC1ChapterDTO getChapter(int chapterId);
    void renameChapter(int chapterId, String title);
    void deleteChapter(int chapterId, boolean confirmed);
}
