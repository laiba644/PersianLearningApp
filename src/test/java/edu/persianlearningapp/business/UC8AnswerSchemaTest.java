package edu.persianlearningapp.business;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the production migration that implements UC8 related-answer deletion. */
public class UC8AnswerSchemaTest {
    private static String migration;

    @BeforeAll
    static void readMigration() throws IOException {
        migration = new String(Files.readAllBytes(
                Paths.get("database", "iteration2_migration.sql")), StandardCharsets.UTF_8);
    }

    @Test
    void deletingQuestionCascadesToMainAnswer() {
        assertQuestionCascade("question_model_answers");
    }

    @Test
    void deletingQuestionCascadesToExtraAnswers() {
        assertQuestionCascade("question_alternatives");
    }

    private void assertQuestionCascade(String table) {
        Matcher definition = Pattern.compile("(?is)CREATE\\s+TABLE\\s+IF\\s+NOT\\s+EXISTS\\s+"
                + table + "\\s*\\(([^;]+);").matcher(migration);
        assertTrue(definition.find(), table);
        Pattern cascade = Pattern.compile("(?is)FOREIGN\\s+KEY\\s*\\(question_id\\)\\s+"
                + "REFERENCES\\s+exercise_questions\\s*\\(question_id\\)\\s+ON\\s+DELETE\\s+CASCADE");
        assertTrue(cascade.matcher(definition.group(1)).find(), table);
    }
}
