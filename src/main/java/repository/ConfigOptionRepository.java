package repository;

import model.ConfigOption;

import java.util.List;

public interface ConfigOptionRepository {
    List<ConfigOption> findByGroup(String groupName);

    /** @return false if an option with this name already exists in the group */
    boolean add(String groupName, ConfigOption option);

    /** @return false if there was no such option */
    boolean remove(String groupName, String optionName);

    boolean isEmpty();
}
