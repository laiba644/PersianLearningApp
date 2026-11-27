package edu.persianlearningapp.business;
import java.util.List;
import edu.persianlearningapp.DTO.UC1ChapterDTO;
import edu.persianlearningapp.dao.IDALFacade;
public class UC10ChapterReadingBO {
    private final IDALFacade dal;
    public UC10ChapterReadingBO(IDALFacade dal) {
        this.dal = dal;
    }
    public List<UC1ChapterDTO> listChapters() {
        return dal.findAll();
    }
}