package service;

import lombok.RequiredArgsConstructor;
import model.ConfigOption;
import model.OptionGroup;
import repository.ConfigOptionRepository;

import java.util.List;

/** Business logic for the list of options customers can choose from (processors, RAM sizes, colors, ...). */
@RequiredArgsConstructor
public class ConfigOptionManager {
    private final ConfigOptionRepository repository;

    /** @return options currently offered in the group */
    public List<ConfigOption> getOptions(OptionGroup group) {
        return repository.findByGroup(group.name());
    }
}
