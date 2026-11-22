package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ChapterComponentDTO;
import java.util.List;

public interface IUC2StructureBO {
    List<ChapterComponentDTO> getStructure(int chapterId);
    void saveStructure(int chapterId, List<ChapterComponentDTO> components);
}
