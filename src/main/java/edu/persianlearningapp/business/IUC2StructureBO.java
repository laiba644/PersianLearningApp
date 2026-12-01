package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;

public interface IUC2StructureBO {
    List<UC2ChapterComponentDTO> getStructure(int chapterId);
    void saveStructure(int chapterId, List<UC2ChapterComponentDTO> components);
}
