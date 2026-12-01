package edu.persianlearningapp.dao;

import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;

/** UC-03 persistence contract, separate from UC-02 structure persistence. */
public interface IUC3ComponentContentDAO {
    UC3ComponentContentDTO findContent(int chapterId, int componentId);
    boolean saveContent(int chapterId, int componentId, String persian, String urdu);
    /** Removes the saved text of a component (FR-CS-04); the component itself stays configured. */
    boolean deleteContent(int chapterId, int componentId);
}
