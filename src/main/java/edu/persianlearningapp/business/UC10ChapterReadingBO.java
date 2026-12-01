package edu.persianlearningapp.business;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.shared.DTO.UC10ChapterReadingDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;
import edu.persianlearningapp.shared.DTO.UC3ComponentContentDTO;
import edu.persianlearningapp.shared.DTO.UC4GlossaryEntryDTO;

public class UC10ChapterReadingBO implements IUC10ChapterReadingBO {
    private final IDALFacade dal;

    public UC10ChapterReadingBO(IDALFacade dal) {
        this.dal = dal;
    }

    @Override
    public List<UC1ChapterDTO> listChapters() {
        return dal.findAll();
    }

    @Override
    public UC10ChapterReadingDTO readChapter(int chapterId) {
        if (chapterId <= 0) {
            throw new BusinessException("درست باب منتخب کریں۔");
        }
        UC1ChapterDTO chapter = dal.findById(chapterId);
        if (chapter == null) {
            throw new BusinessException("منتخب باب موجود نہیں ہے۔");
        }
        List<UC2ChapterComponentDTO> components =
                new ArrayList<>(dal.findComponentsByChapterId(chapterId));
        components.sort(Comparator.comparingInt(UC2ChapterComponentDTO::getDisplayOrder));

        List<UC10ChapterReadingDTO.Section> sections = new ArrayList<>();
        for (UC2ChapterComponentDTO component : components) {
            UC3ComponentContentDTO content = dal.findContent(chapterId, component.getId());
            sections.add(new UC10ChapterReadingDTO.Section(component, content));
        }
        List<UC4GlossaryEntryDTO> glossary = dal.findGlossaryByChapterId(chapterId);
        return new UC10ChapterReadingDTO(chapter, sections, glossary);
    }
}