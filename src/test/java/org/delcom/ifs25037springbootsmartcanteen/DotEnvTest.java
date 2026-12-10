package org.delcom.ifs25037springbootsmartcanteen;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DotEnvTest {

    private final Set<Object> propertyKeysBefore = new HashSet<>(System.getProperties().keySet());

    @AfterEach
    void restoreSystemProperties() {
        for (Object key : new HashSet<>(System.getProperties().keySet())) {
            if (key instanceof String name && !propertyKeysBefore.contains(key)) {
                System.clearProperty(name);
            }
        }
    }

    @Test
    void loadDoesNothingWhenFileDoesNotExist(@TempDir Path tempDir) {
        assertDoesNotThrow(() -> DotEnv.load(tempDir.resolve("missing.env")));
        assertNull(System.getProperty("DOTENV_TEST_MISSING"));
    }

    @Test
    void loadParsesValuesQuotesCommentsAndInvalidLines(@TempDir Path tempDir) throws IOException {
        Path envFile = tempDir.resolve("test.env");
        Files.write(envFile, List.of(
                "# komentar",
                "",
                "DOTENV_TEST_NO_EQUALS",
                "=tanpa_kunci",
                "DOTENV_TEST_PLAIN = plain value ",
                "DOTENV_TEST_DOUBLE=\"double quoted\"",
                "DOTENV_TEST_SINGLE='single quoted'",
                "DOTENV_TEST_UNCLOSED_DOUBLE=\"only opening",
                "DOTENV_TEST_UNCLOSED_SINGLE='only opening",
                "DOTENV_TEST_LONE_QUOTE=\"",
                "DOTENV_TEST_EMPTY="
        ));

        DotEnv.load(envFile);

        assertNull(System.getProperty("DOTENV_TEST_NO_EQUALS"));
        assertEquals("plain value", System.getProperty("DOTENV_TEST_PLAIN"));
        assertEquals("double quoted", System.getProperty("DOTENV_TEST_DOUBLE"));
        assertEquals("single quoted", System.getProperty("DOTENV_TEST_SINGLE"));
        assertEquals("\"only opening", System.getProperty("DOTENV_TEST_UNCLOSED_DOUBLE"));
        assertEquals("'only opening", System.getProperty("DOTENV_TEST_UNCLOSED_SINGLE"));
        assertEquals("\"", System.getProperty("DOTENV_TEST_LONE_QUOTE"));
        assertEquals("", System.getProperty("DOTENV_TEST_EMPTY"));
    }

    @Test
    void loadDoesNotOverrideExistingSystemProperty(@TempDir Path tempDir) throws IOException {
        System.setProperty("DOTENV_TEST_EXISTING", "original");
        Path envFile = tempDir.resolve("test.env");
        Files.writeString(envFile, "DOTENV_TEST_EXISTING=changed\n");

        DotEnv.load(envFile);

        assertEquals("original", System.getProperty("DOTENV_TEST_EXISTING"));
    }

    @Test
    void loadDoesNotOverrideEnvironmentVariable(@TempDir Path tempDir) throws IOException {
        String envName = System.getenv().keySet().stream()
                .filter(name -> name.matches("[A-Za-z_][A-Za-z0-9_]*"))
                .findFirst()
                .orElse(null);
        Assumptions.assumeTrue(envName != null);
        Path envFile = tempDir.resolve("test.env");
        Files.writeString(envFile, envName + "=dari_dotenv\n");

        DotEnv.load(envFile);

        assertNotEquals("dari_dotenv", System.getProperty(envName));
    }

    @Test
    void loadIgnoresUnreadableEnvFile(@TempDir Path tempDir) throws IOException {
        Path directoryAsEnvFile = Files.createDirectory(tempDir.resolve("dir.env"));

        assertDoesNotThrow(() -> DotEnv.load(directoryAsEnvFile));
    }

    @Test
    void loadWithoutArgumentReadsDotEnvInWorkingDirectory() {
        assertDoesNotThrow((org.junit.jupiter.api.function.Executable) DotEnv::load);
    }
}
