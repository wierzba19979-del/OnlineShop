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

    /** @return options currently offered in the group */
    public List<ConfigOption> getOptions(OptionGroup group) {
        return repository.findByGroup(group.name());
    }

    /**
     * Adds an option to a group and saves the list.
     *
     * @throws ConfigurationException   if the group already has an option of that name or the list cannot be saved
     * @throws IllegalArgumentException if the name is blank or the price negative
     */
    public void addOption(OptionGroup group, String name, BigDecimal price) {
        ConfigOption option = new ConfigOption(name, price);
        if (!repository.add(group.name(), option)) {
            throw new ConfigurationException(
                    "Option '" + option.name() + "' already exists in group '" + group.name() + "'.");
        }
    }

    /**
     * Removes an option from a group and saves the list.
     *
     * @throws ConfigurationException if there is no such option or the list cannot be saved
     */
    public void removeOption(OptionGroup group, String name) {
        if (!repository.remove(group.name(), name)) {
            throw new ConfigurationException("Option '" + name + "' not found in group '" + group.name() + "'.");
        }
    }

    /** @return {@code true} if no group has any option */
    public boolean hasNoOptions() {
        return repository.isEmpty();
    }
}
