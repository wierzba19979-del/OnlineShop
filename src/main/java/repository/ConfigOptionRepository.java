package repository;

import model.ConfigOption;

import java.util.List;

/** Storage of the options customers can choose from, grouped by option group name. */
public interface ConfigOptionRepository {
    /** @return the options of the group, empty if the group is unknown */
    List<ConfigOption> findByGroup(String groupName);
}
