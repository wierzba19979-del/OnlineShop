package service;

import model.ConfigOption;
import model.OptionGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import repository.YamlConfigOptionRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigOptionManagerTest {
    private static final OptionGroup PROCESSOR = new OptionGroup("Processor", false);

    private ConfigOptionManager manager;

    @BeforeEach
    void setUp() throws IOException {
        Path file = Files.createTempDirectory("options-test").resolve("options.yml");
        manager = new ConfigOptionManager(new YamlConfigOptionRepository(file, "/options.yml"));
    }

    @Test
    void returnsTheOptionsOfTheRequestedGroup() {
        assertEquals(List.of("Intel Core i5", "Intel Core i7", "Intel Core i9"),
                manager.getOptions(PROCESSOR).stream().map(ConfigOption::name).toList());
    }

    @Test
    void unknownGroupHasNoOptions() {
        assertTrue(manager.getOptions(new OptionGroup("Warranty", false)).isEmpty());
    }
}
