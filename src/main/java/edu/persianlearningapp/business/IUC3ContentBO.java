package edu.persianlearningapp.business;

import java.util.List;

import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;

public interface IUC3ContentBO {
    List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId);
    void saveContent(int chapterId, int componentId, String persian, String urdu);
    void removeContent(int chapterId, int componentId);
    UC3ComponentContentDTO getContent(int chapterId, int componentId);
}
