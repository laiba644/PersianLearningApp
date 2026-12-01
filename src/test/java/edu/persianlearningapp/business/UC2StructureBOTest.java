
package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC2ChapterComponentDTO;

public class UC2StructureBOTest {

    private StructureFakeDALFacade dal;
    private IUC2StructureBO bo;

    @BeforeEach
    void setUp() {
        dal = new StructureFakeDALFacade();
        bo = new UC2StructureBO(dal);

        dal.addChapter(1, "Chapter One");
    }

    // 1. Normal structure saving

    @Test
    void saveStructureSuccessfully() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "LEARNING_OBJECTIVES", 1),
                new UC2ChapterComponentDTO(
                        0, 1, "EXAMPLES", 2)
        );

        bo.saveStructure(1, components);

        assertEquals(1, dal.replaceCalls);
        assertEquals(1, dal.savedChapterId);
        assertEquals(2, dal.savedComponents.size());
    }

    // 2. Component type validation

    @Test
    void saveStructureRejectsUnsupportedComponentType() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "INVALID_COMPONENT", 1)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    @Test
    void saveStructureRejectsBlankComponentType() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "   ", 1)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    @Test
    void saveStructureRejectsNullComponent() {

        List<UC2ChapterComponentDTO> components =
                new ArrayList<UC2ChapterComponentDTO>();

        components.add(null);

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    @Test
    void saveStructureRejectsDuplicateComponentTypes() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "EXAMPLES", 1),
                new UC2ChapterComponentDTO(
                        0, 1, "examples", 2)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    // 3. Display order validation

    @Test
    void saveStructureRejectsZeroDisplayOrder() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "EXAMPLES", 0)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    @Test
    void saveStructureRejectsNegativeDisplayOrder() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "EXAMPLES", -1)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    @Test
    void saveStructureRejectsDuplicateDisplayOrders() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "EXAMPLES", 1),
                new UC2ChapterComponentDTO(
                        0, 1, "LESSON_TEXT", 1)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    @Test
    void saveStructureSortsComponentsByDisplayOrder() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 1, "EXAMPLES", 3),
                new UC2ChapterComponentDTO(
                        0, 1, "LESSON_TEXT", 1),
                new UC2ChapterComponentDTO(
                        0, 1, "LEARNING_OBJECTIVES", 2)
        );

        bo.saveStructure(1, components);

        assertEquals(3, dal.savedComponents.size());

        assertEquals(
                "LESSON_TEXT",
                dal.savedComponents.get(0).getComponentType());

        assertEquals(
                "LEARNING_OBJECTIVES",
                dal.savedComponents.get(1).getComponentType());

        assertEquals(
                "EXAMPLES",
                dal.savedComponents.get(2).getComponentType());
    }

    // 4. Chapter validation

    @Test
    void saveStructureRejectsMissingChapter() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        0, 99, "EXAMPLES", 1)
        );

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(99, components)
        );

        assertEquals(0, dal.replaceCalls);
    }

    @Test
    void saveStructureRejectsInvalidChapterId() {

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(0, new ArrayList<UC2ChapterComponentDTO>())
        );

        assertEquals(0, dal.replaceCalls);
    }

    // 5. Null collection validation

    @Test
    void saveStructureRejectsNullComponentList() {

        assertThrows(
                BusinessException.class,
                () -> bo.saveStructure(1, null)
        );

        assertEquals(0, dal.replaceCalls);
    }

    // 6. Structure retrieval

    @Test
    void getStructureReturnsExistingComponents() {

        List<UC2ChapterComponentDTO> components = Arrays.asList(
                new UC2ChapterComponentDTO(
                        1, 1, "EXAMPLES", 1)
        );

        dal.setStructure(1, components);

        List<UC2ChapterComponentDTO> result =
                bo.getStructure(1);

        assertEquals(1, result.size());
        assertEquals(
                "EXAMPLES",
                result.get(0).getComponentType());
    }

    @Test
    void getStructureRejectsMissingChapter() {

        assertThrows(
                BusinessException.class,
                () -> bo.getStructure(99)
        );
    }

    // Fake DAL for IUC2StructureBO unit tests

    private static class StructureFakeDALFacade
            extends StubDALFacade {

        private final Map<Integer, UC1ChapterDTO> chapters =
                new HashMap<Integer, UC1ChapterDTO>();

        private final Map<Integer, List<UC2ChapterComponentDTO>> structures =
                new HashMap<Integer, List<UC2ChapterComponentDTO>>();

        int replaceCalls = 0;
        int savedChapterId = -1;

        List<UC2ChapterComponentDTO> savedComponents =
                new ArrayList<UC2ChapterComponentDTO>();

        void addChapter(int id, String title) {
            chapters.put(id, new UC1ChapterDTO(id, title));
        }

        void setStructure(
                int chapterId,
                List<UC2ChapterComponentDTO> components) {

            structures.put(chapterId, components);
        }

        @Override
        public UC1ChapterDTO findById(int chapterId) {
            return chapters.get(chapterId);
        }

        @Override
        public List<UC2ChapterComponentDTO> findComponentsByChapterId(
                int chapterId) {

            List<UC2ChapterComponentDTO> result =
                    structures.get(chapterId);

            return result == null
                    ? new ArrayList<UC2ChapterComponentDTO>()
                    : result;
        }

        @Override
        public void replaceStructure(
                int chapterId,
                List<UC2ChapterComponentDTO> components) {

            replaceCalls++;
            savedChapterId = chapterId;

            savedComponents =
                    new ArrayList<UC2ChapterComponentDTO>(components);

            structures.put(chapterId, savedComponents);
        }
    }
}
