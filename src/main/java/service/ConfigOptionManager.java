package service;

import exception.ConfigurationException;
import lombok.RequiredArgsConstructor;
import model.ConfigOption;
import model.OptionGroup;
import repository.ConfigOptionRepository;

import java.math.BigDecimal;
import java.util.List;

/** Business logic for the list of options customers can choose from (processors, RAM sizes, colors, ...). */
@RequiredArgsConstructor
public class ConfigOptionManager {
    private final ConfigOptionRepository repository;

    public List<ConfigOption> getOptions(OptionGroup group) {
        return repository.findByGroup(group.name());
    }

    public void addOption(OptionGroup group, String name, BigDecimal price) {
        ConfigOption option = new ConfigOption(name, price);
        if (!repository.add(group.name(), option)) {
            throw new ConfigurationException(
                    "Option '" + option.name() + "' already exists in group '" + group.name() + "'.");
        }
    }

    public void removeOption(OptionGroup group, String name) {
        if (!repository.remove(group.name(), name)) {
            throw new ConfigurationException("Option '" + name + "' not found in group '" + group.name() + "'.");
        }
    }

    public boolean hasNoOptions() {
        return repository.isEmpty();
    }
}
