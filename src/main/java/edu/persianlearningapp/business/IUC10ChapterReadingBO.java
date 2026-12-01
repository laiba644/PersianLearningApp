package edu.persianlearningapp.business;
import java.util.List;

import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;

public interface IUC10ChapterReadingBO {
    List<UC1ChapterDTO> listChapters();
    UC10ChapterReadingDTO readChapter(int chapterId);
}