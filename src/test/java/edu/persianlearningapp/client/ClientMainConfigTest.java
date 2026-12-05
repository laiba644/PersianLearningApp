package edu.persianlearningapp.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClientMainConfigTest {
    @TempDir
    Path tempDirectory;

    @Test
    void readsAddressPortAndServiceNameFromPropertiesFile() throws IOException {
        String path = writeConfig("192.168.1.25", "23109");

        ClientMain.RmiEndpointConfig config = ClientMain.loadConfig(path);

        assertEquals("192.168.1.25", config.host);
        assertEquals(23109, config.registryPort);
        assertEquals("PersianLearningTest", config.serviceName);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "65536", "invalid"})
    void rejectsInvalidRegistryPort(String port) throws IOException {
        String path = writeConfig("127.0.0.1", port);
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ClientMain.loadConfig(path));
        assertTrue(failure.getMessage().contains("rmi.registryPort"));
    }

    @Test
    void rejectsBlankHost() throws IOException {
        String path = writeConfig("", "1099");
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ClientMain.loadConfig(path));
        assertTrue(failure.getMessage().contains("rmi.host"));
    }

    @Test
    void reportsMissingFile() {
        String path = tempDirectory.resolve("missing.properties").toString();
        IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
                () -> ClientMain.loadConfig(path));
        assertTrue(failure.getMessage().contains(path));
    }

    private String writeConfig(String host, String port) throws IOException {
        String settings = "rmi.host=" + host + "\nrmi.registryPort=" + port
                + "\nrmi.serviceName=PersianLearningTest\n";
        return Files.write(tempDirectory.resolve("client settings.properties"),
                settings.getBytes(StandardCharsets.US_ASCII)).toString();
    }
}
