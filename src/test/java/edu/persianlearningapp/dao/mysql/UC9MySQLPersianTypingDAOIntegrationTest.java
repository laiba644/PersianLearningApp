package edu.persianlearningapp.dao.mysql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import edu.persianlearningapp.DTO.UC11PersianTypingReadDTO;
import edu.persianlearningapp.business.IUC11ExerciseAttemptBO;
import edu.persianlearningapp.business.StubDALFacade;
import edu.persianlearningapp.business.UC11ExerciseLoadingBO;
import edu.persianlearningapp.dao.DataAccessException;
import edu.persianlearningapp.dao.IDALFacade;
import edu.persianlearningapp.dao.IUC11PersianTypingReadDAO;
import edu.persianlearningapp.dao.IUC9PersianTypingDAO;
import edu.persianlearningapp.shared.DTO.ExerciseConfigurationDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResponseDTO;
import edu.persianlearningapp.shared.DTO.ExerciseResultDTO;
import edu.persianlearningapp.shared.DTO.ExerciseTypeEnum;
import edu.persianlearningapp.shared.DTO.UC1ChapterDTO;
import edu.persianlearningapp.shared.DTO.UC8TranslationQuestionDTO;
import edu.persianlearningapp.shared.DTO.UC9AcceptedAlternativeDTO;
import edu.persianlearningapp.shared.DTO.UC9PersianTypingQuestionDTO;

@EnabledIfSystemProperty(named = "uc9.integration.jdbcUrl", matches = ".+")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UC9MySQLPersianTypingDAOIntegrationTest {
    private static final String APPLICATION_SCHEMA = "persian_learning_app_team";
    private final String testSchema = "uc9_test_" + UUID.randomUUID().toString().replace("-", "");
    private boolean testSchemaCreated;
    private Connection connection;
    private UC9MySQLPersianTypingDAO dao;
    private int legacyChapter;
    private int chapterId;

    @BeforeAll
    void migrateIsolatedSchema() throws Exception {
        try (Connection setup = openServer()) {
            execute(setup, "CREATE DATABASE " + testSchema + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            testSchemaCreated = true;
            applyScript(setup, "schema.sql");
            applyScript(setup, "iteration2_migration.sql");
            applyScript(setup, "uc5_option_smallint_migration.sql");
            legacyChapter = insertChapter(setup, "پہلا باب");
            int position = 1;
            for (ExerciseTypeEnum type : ExerciseTypeEnum.values()) {
                if (type != ExerciseTypeEnum.PERSIAN_TYPING) {
                    boolean enabled = type != ExerciseTypeEnum.VOCABULARY_MATCHING;
                    insertConfiguration(setup, legacyChapter, type, enabled);
                    insertQuestion(setup, legacyChapter, type, position++);
                }
            }
            applyScript(setup, "uc9_persian_typing_migration.sql");
        }
    }

    @BeforeEach
    void openTestChapter() throws Exception {
        connection = openTestSchema();
        dao = new UC9MySQLPersianTypingDAO(() -> connection);
        chapterId = insertChapter(connection, "فارسی ٹائپنگ");
    }

    @AfterEach
    void closeTestConnection() throws SQLException {
        if (connection != null) {
            connection.close();
            connection = null;
        }
    }

    @AfterAll
    void dropIsolatedSchema() throws SQLException {
        if (testSchemaCreated) {
            try (Connection cleanup = openServer()) {
                execute(cleanup, "DROP DATABASE " + testSchema);
            }
        }
    }

    @Test
    void migrationPreservesLegacyTypesAndStoresPersianTypingConfiguration() throws SQLException {
        String legacyTypes = "MULTIPLE_CHOICE,VOCABULARY_MATCHING,SENTENCE_COMPLETION,TRANSLATION";
        assertEquals(legacyTypes, scalarString(connection,
                "SELECT GROUP_CONCAT(exercise_type ORDER BY display_order) "
                + "FROM exercise_questions WHERE chapter_id=" + legacyChapter));
        assertEquals("MULTIPLE_CHOICE:1,VOCABULARY_MATCHING:0,SENTENCE_COMPLETION:1,TRANSLATION:1",
                scalarString(connection, "SELECT GROUP_CONCAT(CONCAT(exercise_type, ':', is_enabled) "
                        + "ORDER BY exercise_type) FROM chapter_exercise_types WHERE chapter_id=" + legacyChapter));
        insertConfiguration(connection, legacyChapter, ExerciseTypeEnum.PERSIAN_TYPING, true);
        String persianFlag = " FROM chapter_exercise_types WHERE chapter_id=" + legacyChapter
                + " AND exercise_type='PERSIAN_TYPING'";
        assertEquals(1, scalarInt(connection, "SELECT is_enabled" + persianFlag));
        execute(connection, "UPDATE chapter_exercise_types SET is_enabled=0 WHERE chapter_id=" + legacyChapter
                + " AND exercise_type='PERSIAN_TYPING'");
        assertEquals(0, scalarInt(connection, "SELECT is_enabled" + persianFlag));
        assertEquals(5, scalarInt(connection, "SELECT COUNT(*) FROM chapter_exercise_types WHERE chapter_id=" + legacyChapter));
    }

    @Test
    void editsAndDeletesOnlyTheSelectedPersianQuestionAcrossConnections() throws SQLException {
        assertTrue(dao.findPersianTypingByChapterId(chapterId).isEmpty());
        int legacy = insertQuestion(connection, chapterId, ExerciseTypeEnum.TRANSLATION, 1);
        int first = dao.insertPersianTypingQuestion(draft("  كِتاب؟  ", "دفتر", "جزوه"));
        int second = dao.insertPersianTypingQuestion(draft("درود"));
        int otherChapter = insertChapter(connection, "باب دوم");
        assertNull(dao.findPersianTypingQuestionById(otherChapter, first));
        assertFalse(dao.deletePersianTypingQuestion(otherChapter, first));
        assertFalse(dao.deletePersianTypingQuestion(chapterId, legacy));

        UC9PersianTypingQuestionDTO edit = dao.findPersianTypingQuestionById(chapterId, first);
        int retained = edit.getAlternatives().get(1).getAlternativeId();
        assertEquals(2, edit.getDisplayOrder());
        edit.setModelAnswer("  کتاب من  ");
        edit.setDisplayOrder(99);
        edit.setAlternatives(Arrays.asList(edit.getAlternatives().get(1), alternative("دفترچه")));
        assertTrue(dao.updatePersianTypingQuestion(edit));

        connection.close();
        connection = openTestSchema();
        dao = new UC9MySQLPersianTypingDAO(() -> connection);
        UC9PersianTypingQuestionDTO saved = dao.findPersianTypingQuestionById(chapterId, first);
        assertEquals(2, saved.getDisplayOrder());
        assertEquals(retained, saved.getAlternatives().get(0).getAlternativeId());
        assertEquals("  کتاب من  ", saved.getModelAnswer());
        assertEquals(Arrays.asList("جزوه", "دفترچه"),
                dao.findPersianTypingByChapterId(chapterId).get(0).getAlternatives());
        assertTrue(dao.deletePersianTypingQuestion(chapterId, first));
        assertNull(dao.findPersianTypingQuestionById(chapterId, first));
        assertEquals(0, scalarInt(connection, "SELECT COUNT(*) FROM question_model_answers WHERE question_id=" + first));
        assertEquals(0, scalarInt(connection, "SELECT COUNT(*) FROM question_alternatives WHERE question_id=" + first));
        assertEquals(2, dao.findPersianTypingQuestionById(chapterId, second).getDisplayOrder());
        assertEquals(1, scalarInt(connection, "SELECT display_order FROM exercise_questions WHERE question_id=" + legacy));
    }

    @Test
    void rollsBackInsertAndUpdateWhenAnAlternativeCannotBeSaved() throws SQLException {
        assertThrows(DataAccessException.class,
                () -> dao.insertPersianTypingQuestion(draft("کتاب", "دفتر", null)));
        assertEquals(0, scalarInt(connection, "SELECT COUNT(*) FROM exercise_questions WHERE chapter_id=" + chapterId));
        int questionId = dao.insertPersianTypingQuestion(draft("کتاب", "دفتر", "جزوه"));
        UC9PersianTypingQuestionDTO edit = dao.findPersianTypingQuestionById(chapterId, questionId);
        edit.setPrompt("متن بدل گیا۔");
        edit.setModelAnswer("تبدیل شد");
        edit.setAlternatives(Arrays.asList(edit.getAlternatives().get(1), alternative(null)));

        assertThrows(DataAccessException.class, () -> dao.updatePersianTypingQuestion(edit));
        UC11PersianTypingReadDTO original = dao.findPersianTypingByChapterId(chapterId).get(0);
        assertEquals("نام چیست؟", original.getPrompt());
        assertEquals("کتاب", original.getModelAnswer());
        assertEquals(Arrays.asList("دفتر", "جزوه"), original.getAlternatives());
        assertTrue(connection.getAutoCommit());
    }

    @Test
    void rollsBackDeleteAndCascadesWhenOrderCannotBeSaved() throws SQLException {
        int questionId = dao.insertPersianTypingQuestion(draft("کتاب", "دفتر"));
        int translationId = insertQuestion(connection, chapterId, ExerciseTypeEnum.TRANSLATION, 2);
        execute(connection, "CREATE TRIGGER uc9_order_failure BEFORE UPDATE ON exercise_questions "
                + "FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Test order update failure'");
        try {
            assertThrows(DataAccessException.class, () -> dao.deletePersianTypingQuestion(chapterId, questionId));
        } finally {
            execute(connection, "DROP TRIGGER uc9_order_failure");
        }
        assertEquals(1, scalarInt(connection, "SELECT COUNT(*) FROM question_model_answers WHERE question_id=" + questionId));
        assertEquals(1, scalarInt(connection, "SELECT COUNT(*) FROM question_alternatives WHERE question_id=" + questionId));
        assertEquals(2, scalarInt(connection, "SELECT display_order FROM exercise_questions WHERE question_id=" + translationId));
        assertTrue(connection.getAutoCommit());
    }

    @Test
    void persianReaderReportsMissingModelInsteadOfSkippingTheQuestion() throws SQLException {
        int questionId = dao.insertPersianTypingQuestion(draft("کتاب"));
        execute(connection, "DELETE FROM question_model_answers WHERE question_id=" + questionId);

        DataAccessException failure = assertThrows(DataAccessException.class,
                () -> dao.findPersianTypingByChapterId(chapterId));
        assertTrue(failure.getMessage().contains("missing or blank model answer"));
    }

    @Test
    void persistedReaderWorksWithZohaibsMixedExerciseLoader() throws SQLException {
        int translationId = insertQuestion(connection, chapterId, ExerciseTypeEnum.TRANSLATION, 1);
        int persianId = dao.insertPersianTypingQuestion(draft("  كِتاب؟  ", "دفتر", "جزوه"));
        IDALFacade productionFacade = new MySQLDAOFactory() {
            @Override
            public IUC9PersianTypingDAO createUC9PersianTypingDAO() {
                return dao;
            }
        }.createDALFacade();
        assertTrue(productionFacade instanceof IUC11PersianTypingReadDAO);
        IUC11PersianTypingReadDAO reader = (IUC11PersianTypingReadDAO) productionFacade;
        ExerciseConfigurationDTO configuration = new ExerciseConfigurationDTO(chapterId);
        configuration.addExerciseType(ExerciseTypeEnum.TRANSLATION);
        configuration.addExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
        UC8TranslationQuestionDTO translation = new UC8TranslationQuestionDTO(translationId, chapterId, "سلام", "درود", 1);
        UC11ExerciseLoadingBO loader = new UC11ExerciseLoadingBO(
                new LearnerChapterStub(configuration, translation), reader);

        IUC11ExerciseAttemptBO attempt = loader.startExercise(chapterId);
        assertEquals(2, attempt.getQuestions().size());
        assertEquals(translationId, attempt.getQuestions().get(0).getQuestionId());
        UC11PersianTypingReadDTO question = (UC11PersianTypingReadDTO) attempt.getQuestions().get(1);
        assertEquals(persianId, question.getQuestionId());
        assertEquals(chapterId, question.getChapterId());
        assertEquals(2, question.getDisplayOrder());
        assertEquals("  كِتاب؟  ", question.getModelAnswer());
        assertEquals(Arrays.asList("دفتر", "جزوه"), question.getAlternatives());
        attempt.saveResponse(persianId, ExerciseResponseDTO.forTypedAnswer("دَفتر؟"));
        assertEquals(Collections.singletonList(translationId), attempt.requestSubmission());
        ExerciseResultDTO result = attempt.confirmSubmission();
        assertEquals(100.0, result.getQuestionResults().get(1).getScore(), 0.001);
        assertEquals("  كِتاب؟  ", result.getQuestionResults().get(1).getModelAnswer());
        assertEquals(50.0, result.getOverallScore(), 0.001);

        configuration.removeExerciseType(ExerciseTypeEnum.PERSIAN_TYPING);
        assertEquals(1, loader.startExercise(chapterId).getQuestions().size());
    }

    private Connection openServer() throws SQLException {
        return DriverManager.getConnection(System.getProperty("uc9.integration.jdbcUrl"),
                System.getenv().getOrDefault("UC9_TEST_DB_USER", "root"),
                System.getenv().getOrDefault("UC9_TEST_DB_PASSWORD", ""));
    }

    private Connection openTestSchema() throws SQLException {
        Connection opened = openServer();
        try {
            opened.setCatalog(testSchema);
            return opened;
        } catch (SQLException failure) {
            try {
                opened.close();
            } catch (SQLException closing) {
                failure.addSuppressed(closing);
            }
            throw failure;
        }
    }

    private void applyScript(Connection target, String filename) throws IOException, SQLException {
        String source = new String(Files.readAllBytes(Paths.get("database", filename)), StandardCharsets.UTF_8)
                .replace(APPLICATION_SCHEMA, testSchema);
        for (String statement : source.split(";")) {
            if (!statement.trim().isEmpty()) {
                execute(target, statement);
            }
        }
    }

    private static int insertChapter(Connection target, String title) throws SQLException {
        try (PreparedStatement insert = target.prepareStatement(
                "INSERT INTO chapters (title) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            insert.setString(1, title);
            return generatedId(insert);
        }
    }

    private static void insertConfiguration(Connection target, int chapter, ExerciseTypeEnum type, boolean enabled)
            throws SQLException {
        try (PreparedStatement insert = target.prepareStatement(
                "INSERT INTO chapter_exercise_types (chapter_id, exercise_type, is_enabled) VALUES (?, ?, ?)")) {
            insert.setInt(1, chapter);
            insert.setString(2, type.name());
            insert.setBoolean(3, enabled);
            assertEquals(1, insert.executeUpdate());
        }
    }

    private static int insertQuestion(Connection target, int chapter, ExerciseTypeEnum type, int order)
            throws SQLException {
        try (PreparedStatement insert = target.prepareStatement(
                "INSERT INTO exercise_questions (chapter_id, exercise_type, prompt, display_order) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            insert.setInt(1, chapter);
            insert.setString(2, type.name());
            insert.setString(3, "سلام");
            insert.setInt(4, order);
            return generatedId(insert);
        }
    }

    private static int generatedId(PreparedStatement insert) throws SQLException {
        assertEquals(1, insert.executeUpdate());
        try (ResultSet keys = insert.getGeneratedKeys()) {
            assertTrue(keys.next());
            return keys.getInt(1);
        }
    }

    private UC9PersianTypingQuestionDTO draft(String model, String... answers) {
        UC9PersianTypingQuestionDTO question = new UC9PersianTypingQuestionDTO(0, chapterId, "نام چیست؟", model, 0);
        List<UC9AcceptedAlternativeDTO> alternatives = new ArrayList<>();
        for (String answer : answers) {
            alternatives.add(alternative(answer));
        }
        question.setAlternatives(alternatives);
        return question;
    }

    private static UC9AcceptedAlternativeDTO alternative(String text) {
        return new UC9AcceptedAlternativeDTO(0, 0, text, 0);
    }

    private static void execute(Connection target, String sql) throws SQLException {
        try (Statement statement = target.createStatement()) {
            statement.execute(sql);
        }
    }

    private static int scalarInt(Connection target, String sql) throws SQLException {
        return Integer.parseInt(scalarString(target, sql));
    }

    private static String scalarString(Connection target, String sql) throws SQLException {
        try (Statement statement = target.createStatement(); ResultSet row = statement.executeQuery(sql)) {
            assertTrue(row.next());
            return row.getString(1);
        }
    }

    private static final class LearnerChapterStub extends StubDALFacade {
        private final ExerciseConfigurationDTO configuration;
        private final UC8TranslationQuestionDTO translation;

        private LearnerChapterStub(ExerciseConfigurationDTO configuration, UC8TranslationQuestionDTO translation) {
            this.configuration = configuration;
            this.translation = translation;
        }

        @Override
        public UC1ChapterDTO findById(int chapterId) {
            return new UC1ChapterDTO(chapterId, "فارسی ٹائپنگ");
        }

        @Override
        public ExerciseConfigurationDTO findExerciseConfiguration(int chapterId) {
            return configuration;
        }

        @Override
        public List<UC8TranslationQuestionDTO> findTranslationsByChapterId(int chapterId) {
            return Collections.singletonList(translation);
        }
    }
}
