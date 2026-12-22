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

    /**
     * Sum of the prices of all chosen options; added to the base price of the product.
     *
     * @return the surcharge, zero for an empty configuration
     */
    public BigDecimal extraPrice() {
        return selections.values().stream()
                .flatMap(List::stream)
                .map(ConfigOption::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Human-readable summary, e.g. {@code Processor: Intel Core i7, RAM: 16 GB}.
     * Several options in one group are joined with {@code +}; an empty group is shown as {@code none}.
     *
     * @return the description
     */
    public String describe() {
        return selections.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + (entry.getValue().isEmpty()
                        ? "none"
                        : entry.getValue().stream().map(ConfigOption::name).collect(Collectors.joining(" + "))))
                .collect(Collectors.joining(", "));
    }

    /**
     * Configuration of a product that has nothing to configure.
     *
     * @return an empty configuration
     */
    public static ProductConfiguration none() {
        return new ProductConfiguration(Map.of());
    }

    /** @return {@code true} if no option group is part of this configuration */
    public boolean isEmpty() {
        return selections.isEmpty();
    }
}
