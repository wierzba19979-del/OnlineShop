package model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Immutable set of options chosen by the customer: option group name -> chosen options. */
public record ProductConfiguration(Map<String, List<ConfigOption>> selections) {

    public ProductConfiguration {
        if (selections == null) {
            throw new IllegalArgumentException("Selections cannot be null.");
        }
        Map<String, List<ConfigOption>> copy = new LinkedHashMap<>();
        selections.forEach((group, options) -> copy.put(group,
                options.stream().sorted(Comparator.comparing(ConfigOption::name)).toList()));
        selections = Collections.unmodifiableMap(copy);
    }

    public BigDecimal extraPrice() {
        return selections.values().stream()
                .flatMap(List::stream)
                .map(ConfigOption::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public String describe() {
        return selections.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + (entry.getValue().isEmpty()
                        ? "none"
                        : entry.getValue().stream().map(ConfigOption::name).collect(Collectors.joining(" + "))))
                .collect(Collectors.joining(", "));
    }

    public static ProductConfiguration none() {
        return new ProductConfiguration(Map.of());
    }

    public boolean isEmpty() {
        return selections.isEmpty();
    }
}
