package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.DTO.UC3ComponentContentDTO;
import java.util.List;

public interface IUC3ContentBO {
    List<UC2ChapterComponentDTO> listConfiguredComponents(int chapterId);
    void saveContent(int chapterId, int componentId, String persian, String urdu);
    void removeContent(int chapterId, int componentId);
    UC3ComponentContentDTO getContent(int chapterId, int componentId);
}
