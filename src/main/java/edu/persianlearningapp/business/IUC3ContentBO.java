package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ChapterComponentDTO;
import edu.persianlearningapp.DTO.ComponentContentDTO;
import java.util.List;

public interface IUC3ContentBO {
    List<ChapterComponentDTO> listConfiguredComponents(int chapterId);
    void saveContent(int chapterId, int componentId, String persian, String urdu);
    void removeContent(int chapterId, int componentId);
    ComponentContentDTO getContent(int chapterId, int componentId);
}
