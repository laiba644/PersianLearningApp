
package edu.persianlearningapp.business;

import edu.persianlearningapp.DTO.ChapterDTO;
import edu.persianlearningapp.DTO.ChapterComponentDTO;
import edu.persianlearningapp.DTO.ComponentType;
import edu.persianlearningapp.dao.IDALFacade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UC2StructureBO implements IUC2StructureBO {

    private final IDALFacade dal;

    public UC2StructureBO(IDALFacade dal) {
        if (dal == null) {
            throw new IllegalArgumentException("DAL facade is required.");
        }
        this.dal = dal;
    }
    @Override
    public List<ChapterComponentDTO> getStructure(int chapterId) {
        requirePositiveId(chapterId);
        requireChapterExists(chapterId);
        List<ChapterComponentDTO> components =
                dal.findComponentsByChapterId(chapterId);

        if (components == null) {
            throw new BusinessException(
                    "Could not load the chapter structure.");
        }
        return components;
    }
    @Override
    public void saveStructure(
            int chapterId,
            List<ChapterComponentDTO> components) {

        requirePositiveId(chapterId);
        requireChapterExists(chapterId);

        if (components == null) {
            throw new BusinessException(
                    "Chapter components are required.");
        }

        List<ChapterComponentDTO> validatedComponents =new ArrayList<ChapterComponentDTO>();
        Set<String> usedTypes = new HashSet<String>();
        Set<Integer> usedOrders = new HashSet<Integer>();
        for (ChapterComponentDTO component : components) {
            if (component == null) {
                throw new BusinessException(
                        "A chapter component cannot be null.");
            }
            String type = component.getComponentType();
            if (type == null || type.trim().isEmpty()) {
                throw new BusinessException(
                        "Component type is required.");
            }
            ComponentType componentType;
            try {
                componentType = ComponentType.valueOf(
                        type.trim().toUpperCase());
            } catch (IllegalArgumentException exception) {
                throw new BusinessException(
                        "Unsupported component type: " + type);
            }
            int displayOrder = component.getDisplayOrder();
            if (displayOrder <= 0) {
                throw new BusinessException(
                        "Display order must be a positive integer.");
            }
            if (!usedTypes.add(componentType.name())) {
                throw new BusinessException(
                        "A component type cannot be added more than once: "
                                + componentType.name());
            }
            if (!usedOrders.add(displayOrder)) {
                throw new BusinessException(
                        "Display order values must be unique.");
            }
            validatedComponents.add(
                    new ChapterComponentDTO( 0,chapterId,componentType.name(),displayOrder));
        }
        Collections.sort(
                validatedComponents,
                new Comparator<ChapterComponentDTO>() {
                    @Override
                    public int compare(ChapterComponentDTO first,ChapterComponentDTO second) {
                    	return Integer.compare(first.getDisplayOrder(),second.getDisplayOrder());
                    }
                });

        dal.replaceStructure(chapterId, validatedComponents);
    }
    private void requireChapterExists(int chapterId) {
        ChapterDTO chapter = dal.findById(chapterId);
        if (chapter == null) {
            throw new BusinessException(
                    "Chapter not found: " + chapterId);
        }
    }
    private void requirePositiveId(int chapterId) {
        if (chapterId <= 0) {
            throw new BusinessException(
                    "Chapter id must be positive.");
        }
    }
}
