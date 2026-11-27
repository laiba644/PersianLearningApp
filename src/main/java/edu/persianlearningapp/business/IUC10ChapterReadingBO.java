package edu.persianlearningapp.business;
import java.util.List;
import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.DTO.UC10ChapterReadingDTO;

public interface IUC10ChapterReadingBO {
    List<UC1ChapterDTO> listChapters();
    UC10ChapterReadingDTO readChapter(int chapterId);
}