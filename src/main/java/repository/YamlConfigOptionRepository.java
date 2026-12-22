package repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import exception.ConfigurationException;
import model.ConfigOption;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps configuration options in a YAML file: option group name -> list of {@code name}/{@code price}.
 * <p>
 * When the file does not exist yet, it is created from a default file shipped inside the application
 * (a classpath resource). From then on the external file is the single source of truth, so options
 * can be edited by hand (restart to reload) or through the application without rebuilding it.
 */
public class YamlConfigOptionRepository implements ConfigOptionRepository {
    private static final TypeReference<LinkedHashMap<String, List<ConfigOption>>> FILE_CONTENT =
            new TypeReference<>() {
            };

    private final YAMLMapper mapper = new YAMLMapper();
    private final Path filePath;
    private final Map<String, List<ConfigOption>> options = new LinkedHashMap<>();

    /**
     * @param filePath        external file edited at runtime, e.g. {@code options.yml}
     * @param defaultResource classpath resource copied to {@code filePath} on first start, e.g. {@code /options.yml}
     */
    public YamlConfigOptionRepository(Path filePath, String defaultResource) {
        this.filePath = filePath;
        createFromDefaultsIfMissing(defaultResource);
        load();
    }

    @Override
    public synchronized List<ConfigOption> findByGroup(String groupName) {
        return List.copyOf(options.getOrDefault(groupName, List.of()));
    }

    @Override
    public synchronized boolean add(String groupName, ConfigOption option) {
        List<ConfigOption> group = options.computeIfAbsent(groupName, key -> new ArrayList<>());
        if (group.stream().anyMatch(existing -> existing.name().equalsIgnoreCase(option.name()))) {
            return false;
        }
        group.add(option);
        try {
            save();
        } catch (ConfigurationException e) {
            group.remove(option);
            throw e;
        }
        return true;
    }

    @Override
    public synchronized boolean remove(String groupName, String optionName) {
        List<ConfigOption> group = options.get(groupName);
        if (group == null) {
            return false;
        }
        List<ConfigOption> backup = List.copyOf(group);
        if (!group.removeIf(existing -> existing.name().equalsIgnoreCase(optionName.trim()))) {
            return false;
        }
        try {
            save();
        } catch (ConfigurationException e) {
            group.clear();
            group.addAll(backup);
            throw e;
        }
        return true;
    }

    @Override
    public synchronized boolean isEmpty() {
        return options.values().stream().allMatch(List::isEmpty);
    }

    private void createFromDefaultsIfMissing(String defaultResource) {
        if (Files.exists(filePath)) {
            return;
        }
        try (InputStream defaults = YamlConfigOptionRepository.class.getResourceAsStream(defaultResource)) {
            if (defaults != null) {
                Files.copy(defaults, filePath);
            }
        } catch (IOException e) {
            throw new ConfigurationException("Failed to create options file " + filePath, e);
        }
    }

    private void load() {
        try {
            if (!Files.exists(filePath) || Files.size(filePath) == 0) {
                return;
            }
            Map<String, List<ConfigOption>> loaded = mapper.readValue(filePath.toFile(), FILE_CONTENT);
            if (loaded != null) {
                loaded.forEach((group, list) -> options.put(group, readGroup(group, list)));
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new ConfigurationException("Invalid options file " + filePath + ": " + e.getMessage(), e);
        }
    }

    /** A group without any entries is read by the YAML parser as {@code null}; it is treated as an empty group. */
    private static List<ConfigOption> readGroup(String group, List<ConfigOption> list) {
        if (list == null) {
            return new ArrayList<>();
        }
        if (list.contains(null)) {
            throw new IllegalArgumentException("Empty entry in group '" + group + "'.");
        }
        return new ArrayList<>(list);
    }

    private void save() {
        Path temporary = filePath.resolveSibling(filePath.getFileName() + ".tmp");
        try {
            mapper.writeValue(temporary.toFile(), options);
            Files.move(temporary, filePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ConfigurationException("Failed to save options file " + filePath, e);
        }
    }
}
