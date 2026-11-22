package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.UC1ChapterDTO;
import java.util.List;

public interface IUC1ChapterBO {
    int createChapter(String title);
    List<UC1ChapterDTO> listChapters();
    UC1ChapterDTO getChapter(int chapterId);
    void renameChapter(int chapterId, String title);
    void deleteChapter(int chapterId, boolean confirmed);
}
