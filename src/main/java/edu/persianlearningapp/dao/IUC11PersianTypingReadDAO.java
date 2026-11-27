package edu.persianlearningapp.dao;

import java.util.List;

import edu.persianlearningapp.DTO.UC11PersianTypingReadDTO;

public interface IUC11PersianTypingReadDAO {

    List<UC11PersianTypingReadDTO>
            findPersianTypingByChapterId(int chapterId);
}