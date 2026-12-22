package repository;

import exception.ConfigurationException;
import model.ConfigOption;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class YamlConfigOptionRepositoryTest {
    private static final String DEFAULTS = "/options.yml";

    private Path file;

    @BeforeEach
    void setUp() throws IOException {
        file = Files.createTempDirectory("options-test").resolve("options.yml");
    }

    private YamlConfigOptionRepository open() {
        return new YamlConfigOptionRepository(file, DEFAULTS);
    }

    private static ConfigOption option(String name, String price) {
        return new ConfigOption(name, new BigDecimal(price));
    }

    @Test
    void firstStartCreatesExternalFileFromDefaults() {
        YamlConfigOptionRepository repository = open();

        assertTrue(Files.exists(file));
        List<ConfigOption> processors = repository.findByGroup("Processor");
        assertEquals(3, processors.size());
        assertEquals(option("Intel Core i5", "0"), processors.get(0));
    }

    @Test
    void existingFileIsNeverOverwrittenByDefaults() throws IOException {
        Files.writeString(file, "Processor:\n  - { name: \"Custom CPU\", price: 1 }\n");

        YamlConfigOptionRepository repository = open();

        assertEquals(List.of(option("Custom CPU", "1")), repository.findByGroup("Processor"));
        assertTrue(repository.findByGroup("RAM").isEmpty());
    }

    @Test
    void editedFileIsUsedAfterRestart() throws IOException {
        open();
        Files.writeString(file, "Processor:\n  - { name: \"AMD Ryzen 9\", price: 1800 }\n");

        assertEquals(List.of(option("AMD Ryzen 9", "1800")), open().findByGroup("Processor"));
    }

    @Test
    void invalidFilesAreReportedAsConfigurationException() throws IOException {
        String[] brokenFiles = {
                "Processor:\n  - { name: \"CPU\", price: -5 }\n",
                "Processor:\n  - { name: \"CPU\" }\n",
                "Processor:\n  - { name: \"\", price: 5 }\n",
                "Processor:\n  - { name: \"CPU\", prise: 5 }\n",
                "Processor: [unclosed\n",
        };
        for (String content : brokenFiles) {
            Files.writeString(file, content);
            assertThrows(ConfigurationException.class, this::open);
        }
    }

    @Test
    void emptyFileMeansNoOptions() throws IOException {
        Files.writeString(file, "");

        assertTrue(open().findByGroup("Processor").isEmpty());
    }

    @Test
    void missingDefaultsAndMissingFileGiveEmptyRepository() {
        YamlConfigOptionRepository repository = new YamlConfigOptionRepository(file, "/no-such-defaults.yml");

        assertTrue(repository.findByGroup("Processor").isEmpty());
        assertFalse(Files.exists(file));
    }

    @Test
    void foundOptionsCannotBeModifiedFromOutside() {
        List<ConfigOption> found = open().findByGroup("Processor");

        assertThrows(UnsupportedOperationException.class, () -> found.add(option("x", "1")));
    }

    @Test
    void groupWithoutEntriesIsTreatedAsEmpty() throws IOException {
        Files.writeString(file, "Processor:\nRAM:\n  - { name: \"16 GB\", price: 300 }\n");

        YamlConfigOptionRepository repository = open();

        assertTrue(repository.findByGroup("Processor").isEmpty());
        assertEquals(1, repository.findByGroup("RAM").size());
    }

    @Test
    void emptyEntryInGroupIsReportedAsConfigurationError() throws IOException {
        Files.writeString(file, "Processor:\n  -\n");

        assertThrows(ConfigurationException.class, this::open);
    }
}
