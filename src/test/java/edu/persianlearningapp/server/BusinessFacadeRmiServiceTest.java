package edu.persianlearningapp.server;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import edu.persianlearningapp.business.BusinessException;
import edu.persianlearningapp.business.ExerciseDTOMapper;
import edu.persianlearningapp.business.IBusinessFacade;
import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.business.UC12ResultsBO;
import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.server.business.ExerciseSessionRegistry;
import edu.persianlearningapp.shared.ContractVersion;
import edu.persianlearningapp.shared.RemoteBusinessException;
import edu.persianlearningapp.shared.RemoteFailureTypeEnum;
import edu.persianlearningapp.shared.DTO.ExercisePresentationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseQuestionSubmissionDTO;
import edu.persianlearningapp.shared.DTO.ExerciseSubmissionDTO;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC7SentenceCompletionQuestionDTO;

class BusinessFacadeRmiServiceTest {
    private static final int CHAPTER_ID = 13;
    private static final int QUESTION_ID = 29;

    @Test
    void contractAndChapterReadDelegateToBusinessLayer() throws Exception {
        UC1ChapterDTO chapter = new UC1ChapterDTO(CHAPTER_ID, "آزمائش");
        BusinessFacadeRmiService server = service((p, method, args) -> {
            assertEquals("getChapter", method.getName());
            assertArrayEquals(new Object[]{CHAPTER_ID}, args);
            return chapter;
        });

        assertEquals(ContractVersion.CURRENT, server.getContractVersion());
        assertEquals("7", server.getChapterRevision(CHAPTER_ID));
        assertSame(chapter, server.getChapter(CHAPTER_ID));
    }

    @Test
    void invalidIdsAndRevisionDoNotReachBusinessLayer() {
        BusinessFacadeRmiService server = service((p, method, args) -> {
            throw new AssertionError("Unexpected BLL call: " + method.getName());
        });
        failure(RemoteFailureTypeEnum.VALIDATION, () -> server.getChapter(0));
        failure(RemoteFailureTypeEnum.VALIDATION, () -> server.startExercise(-1));
        failure(RemoteFailureTypeEnum.VALIDATION,
                () -> server.saveQuestionOrder(CHAPTER_ID, Arrays.asList(20, 19), "0"));
        failure(RemoteFailureTypeEnum.VALIDATION, () -> server.submitExercise(null));
    }

    @Test
    void writeDelegatesOnlyWhenRevisionGuardAllowsIt() throws Exception {
        AtomicInteger writes = new AtomicInteger();
        List<Integer> order = Arrays.asList(20, 19);
        BusinessFacadeRmiService server = service((p, method, args) -> {
            if ("getQuestionOrder".equals(method.getName())) {
                assertArrayEquals(new Object[]{CHAPTER_ID}, args);
                return Arrays.asList(19, 20);
            }
            assertEquals("saveQuestionOrder", method.getName());
            assertArrayEquals(new Object[]{CHAPTER_ID, order}, args);
            writes.incrementAndGet();
            return null;
        });
        failure(RemoteFailureTypeEnum.CONFLICT,
                () -> server.saveQuestionOrder(CHAPTER_ID, order, "6"));
        assertEquals(0, writes.get());
        server.saveQuestionOrder(CHAPTER_ID, order, "7");
        assertEquals(1, writes.get());
    }

    @Test
    void ruleRejectionAndDatabaseFailureHaveDifferentSafeCategories() {
        String internal = "internal SQL marker";
        BusinessFacadeRmiService rule = service((p, method, args) -> {
            throw new BusinessException(internal);
        });
        RemoteBusinessException business = failure(RemoteFailureTypeEnum.BUSINESS,
                () -> rule.createChapter("آزمائش"));
        assertFalse(business.getMessage().contains(internal));

        BusinessFacadeRmiService database = service((p, method, args) -> {
            throw new DataAccessException("DAO failure", new SQLException(internal));
        });
        RemoteBusinessException server = failure(RemoteFailureTypeEnum.SERVER,
                () -> database.getChapter(CHAPTER_ID));
        assertFalse(server.getMessage().contains("DAO failure"));
        assertFalse(server.getMessage().contains(internal));
        assertNull(server.getCause());
    }

    @Test
    void startUsesRealMapperAndRejectsIncompleteSubmissionBeforeSavingAnswers() throws Exception {
        String prompt = "این یک ____ است";
        IUC11ExerciseAttemptBO attempt = stub(IUC11ExerciseAttemptBO.class, (p, method, args) -> {
            switch (method.getName()) {
                case "getChapterId":
                    return CHAPTER_ID;
                case "getQuestions":
                    return Collections.singletonList(new UC7SentenceCompletionQuestionDTO(
                            QUESTION_ID, CHAPTER_ID, prompt, "کتاب", 1));
                default:
                    throw new AssertionError("Invalid submission reached " + method.getName());
            }
        });

        BusinessFacadeRmiService server = service((p, method, args) -> {
            assertArrayEquals(new Object[]{CHAPTER_ID}, args);
            switch (method.getName()) {
                case "getChapter":
                    return new UC1ChapterDTO(CHAPTER_ID, "آزمائش");
                case "startExercise":
                    return attempt;
                default:
                    throw new AssertionError(method.getName());
            }
        });

        ExercisePresentationDTO first = server.startExercise(CHAPTER_ID);
        ExercisePresentationDTO second = server.startExercise(CHAPTER_ID);
        assertNotEquals(first.getExerciseId(), second.getExerciseId());
        assertEquals(1, first.getQuestions().size());
        assertEquals(QUESTION_ID, first.getQuestions().get(0).getQuestionId());
        assertEquals(prompt, first.getQuestions().get(0).getPrompt());

        failure(RemoteFailureTypeEnum.VALIDATION, () -> server.submitExercise(
                new ExerciseSubmissionDTO(first.getExerciseId(), CHAPTER_ID, true,
                        Collections.<ExerciseQuestionSubmissionDTO>emptyList())));
    }

    private static BusinessFacadeRmiService service(InvocationHandler handler) {
        return new BusinessFacadeRmiService(
                stub(IBusinessFacade.class, handler), id -> "7",
                (id, title, revision) -> { throw new AssertionError("Unexpected rename"); },
                (id, revision) -> { throw new AssertionError("Unexpected deletion"); },
                (id, revision, write) -> {
                    assertEquals(CHAPTER_ID, id);
                    if (revision != 7) {
                        return false;
                    }
                    write.run();
                    return true;
                },
                new ExerciseDTOMapper(), new ExerciseSessionRegistry(), new UC12ResultsBO());
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private static RemoteBusinessException failure(RemoteFailureTypeEnum kind,
            org.junit.jupiter.api.function.Executable action) {
        RemoteBusinessException ex = assertThrows(RemoteBusinessException.class, action);
        assertEquals(kind, ex.getFailureType());
        return ex;
    }
}
