package edu.persianlearningapp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerConfigTest {
    private static final String DATABASE_URL = "jdbc:mysql://127.0.0.1:3307/persian_test";

    @TempDir
    Path tempDirectory;

    @Test
    void readsDatabaseSettingsFromPropertiesFile() throws IOException {
        ServerConfig config = ServerConfig.load(writeConfig(DATABASE_URL, "test_user", "test-password"));

        assertEquals(DATABASE_URL, config.databaseUrl);
        assertEquals("test_user", config.databaseUser);
        assertEquals("test-password", config.databasePassword);
    }

    @Test
    void acceptsAnEmptyDatabasePassword() throws IOException {
        ServerConfig config = ServerConfig.load(writeConfig(DATABASE_URL, "test_user", ""));
        assertEquals("", config.databasePassword);
    }

    @Test
    void rejectsAnInvalidDatabaseUrl() throws IOException {
        String[] args = writeConfig("invalid", "test_user", "test-password");
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ServerConfig.load(args));
        assertTrue(failure.getMessage().contains("db.url"));
    }

    @Test
    void rejectsABlankDatabaseUser() throws IOException {
        String[] args = writeConfig(DATABASE_URL, "", "test-password");
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ServerConfig.load(args));
        assertTrue(failure.getMessage().contains("db.user"));
    }

    @Test
    void reportsMissingFile() {
        String path = tempDirectory.resolve("missing.properties").toString();
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ServerConfig.load(new String[]{path}));
        assertTrue(failure.getMessage().contains(path));
    }

    private String[] writeConfig(String url, String user, String password) throws IOException {
        String settings = "db.url=" + url + "\ndb.user=" + user + "\ndb.password=" + password + "\n";
        Path file = Files.write(tempDirectory.resolve("server settings.properties"),
                settings.getBytes(StandardCharsets.US_ASCII));
        return new String[]{file.toString()};
    }
}
