package service;

import exception.ConfigurationException;
import model.OptionGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import repository.YamlConfigOptionRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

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
    void addedOptionIsImmediatelyAvailableWithoutAnyCodeChange() {
        manager.addOption(PROCESSOR, "AMD Ryzen 9", new BigDecimal("1800"));

        assertTrue(manager.getOptions(PROCESSOR).stream()
                .anyMatch(o -> o.name().equals("AMD Ryzen 9") && o.price().compareTo(new BigDecimal("1800")) == 0));
    }

    @Test
    void duplicateOptionIsRejected() {
        assertThrows(ConfigurationException.class,
                () -> manager.addOption(PROCESSOR, "Intel Core i5", BigDecimal.ONE));
    }

    @Test
    void invalidOptionDataIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> manager.addOption(PROCESSOR, " ", BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> manager.addOption(PROCESSOR, "CPU", new BigDecimal("-1")));
        assertThrows(IllegalArgumentException.class, () -> manager.addOption(PROCESSOR, "CPU", null));
    }

    @Test
    void removingMissingOptionIsAnError() {
        assertThrows(ConfigurationException.class, () -> manager.removeOption(PROCESSOR, "Pentium"));
    }

    @Test
    void removedOptionDisappears() {
        manager.removeOption(PROCESSOR, "Intel Core i9");

        assertEquals(2, manager.getOptions(PROCESSOR).size());
    }
}
