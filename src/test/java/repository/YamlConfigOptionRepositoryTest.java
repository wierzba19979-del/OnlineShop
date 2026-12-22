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
        assertFalse(repository.isEmpty());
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
    void addedOptionSurvivesRestart() {
        open().add("Processor", option("Ryzen 9", "1800"));

        List<ConfigOption> afterRestart = open().findByGroup("Processor");

        assertTrue(afterRestart.contains(option("Ryzen 9", "1800")));
        assertEquals(4, afterRestart.size());
    }

    @Test
    void removedOptionStaysRemovedAfterRestart() {
        assertTrue(open().remove("Processor", "intel core i9"));

        List<ConfigOption> afterRestart = open().findByGroup("Processor");

        assertEquals(2, afterRestart.size());
        assertFalse(afterRestart.contains(option("Intel Core i9", "2000")));
    }

    @Test
    void duplicateNameInTheSameGroupIsRejectedIgnoringCase() {
        YamlConfigOptionRepository repository = open();

        assertFalse(repository.add("Processor", option("INTEL CORE I5", "1")));

        assertEquals(3, repository.findByGroup("Processor").size());
    }

    @Test
    void sameNameInAnotherGroupIsAllowed() {
        YamlConfigOptionRepository repository = open();

        assertTrue(repository.add("RAM", option("Intel Core i5", "1")));
    }

    @Test
    void addingToUnknownGroupCreatesIt() {
        YamlConfigOptionRepository repository = open();

        assertTrue(repository.add("Warranty", option("3 years", "199")));

        assertEquals(List.of(option("3 years", "199")), open().findByGroup("Warranty"));
    }

    @Test
    void removingMissingOptionOrGroupReturnsFalse() {
        YamlConfigOptionRepository repository = open();

        assertFalse(repository.remove("Processor", "Pentium"));
        assertFalse(repository.remove("Nope", "x"));
    }

    @Test
    void namesWithSpecialCharactersSurviveRoundTrip() {
        String tricky = "Case; \"pro\" #1: {a, b} | x";
        open().add("Accessories", option(tricky, "10"));

        assertTrue(open().findByGroup("Accessories").contains(option(tricky, "10")));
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

        assertTrue(open().isEmpty());
    }

    @Test
    void missingDefaultsAndMissingFileGiveEmptyRepositoryAndFileIsCreatedOnFirstChange() {
        YamlConfigOptionRepository repository = new YamlConfigOptionRepository(file, "/no-such-defaults.yml");

        assertTrue(repository.isEmpty());
        assertFalse(Files.exists(file));
        repository.add("Processor", option("CPU", "1"));
        assertTrue(Files.exists(file));
    }

    @Test
    void foundOptionsCannotBeModifiedFromOutside() {
        List<ConfigOption> found = open().findByGroup("Processor");

        assertThrows(UnsupportedOperationException.class, () -> found.add(option("x", "1")));
    }

    @Test
    void failedSaveLeavesTheRepositoryUnchanged() throws IOException {
        YamlConfigOptionRepository repository = open();
        Files.createDirectory(file.resolveSibling("options.yml.tmp"));

        assertThrows(ConfigurationException.class, () -> repository.add("Processor", option("Ryzen", "1")));
        assertThrows(ConfigurationException.class, () -> repository.remove("Processor", "Intel Core i5"));

        assertEquals(3, repository.findByGroup("Processor").size());
        assertEquals(option("Intel Core i5", "0"), repository.findByGroup("Processor").get(0));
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
