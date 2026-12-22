package repository;

import model.ConfigOption;

import java.util.List;

/** Storage of the options customers can choose from, grouped by option group name. */
public interface ConfigOptionRepository {
    /** @return the options of the group, empty if the group is unknown */
    List<ConfigOption> findByGroup(String groupName);

    /** @return false if an option with this name already exists in the group */
    boolean add(String groupName, ConfigOption option);

    /** @return false if there was no such option */
    boolean remove(String groupName, String optionName);

    /** @return {@code true} if there are no options in any group */
    boolean isEmpty();
}
