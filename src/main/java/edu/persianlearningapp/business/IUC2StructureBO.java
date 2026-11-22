package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.UC2ChapterComponentDTO;
import java.util.List;

public interface IUC2StructureBO {
    List<UC2ChapterComponentDTO> getStructure(int chapterId);
    void saveStructure(int chapterId, List<UC2ChapterComponentDTO> components);
}
