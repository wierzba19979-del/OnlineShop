package model;

import exception.ConfigurationException;
import exception.OutOfStockException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@SuperBuilder
@AllArgsConstructor
@Getter
@ToString
public abstract class Product {
    private long id;
    @Setter
    private volatile String name;
    @Setter
    private volatile BigDecimal price;
    private volatile int availableQuantity;

    public synchronized void setAvailableQuantity(int availableQuantity) {
        if (availableQuantity < 0) {
            throw new IllegalArgumentException("Available quantity cannot be negative.");
        }
        this.availableQuantity = availableQuantity;
    }

    public synchronized void assignId(long id) {
        if (this.id != 0) {
            throw new IllegalStateException("Product already has an id.");
        }
        this.id = id;
    }

    public boolean isSameProductAs(Product other) {
        return other != null && getClass() == other.getClass() && id == other.id;
    }

    public synchronized void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        if (this.availableQuantity < quantity) {
            throw new OutOfStockException(this.name, this.availableQuantity, quantity);
        }
        this.availableQuantity -= quantity;
    }

    public synchronized void increaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        this.availableQuantity = Math.addExact(this.availableQuantity, quantity);
    }

    public List<OptionGroup> getOptionGroups() {
        return List.of();
    }

    public ProductConfiguration configure(Map<OptionGroup, List<ConfigOption>> choices) {
        if (choices == null) {
            throw new ConfigurationException("Choices cannot be null.");
        }
        List<OptionGroup> groups = getOptionGroups();
        if (!groups.containsAll(choices.keySet())) {
            throw new ConfigurationException("Unknown option group for product '" + getName() + "'.");
        }
        Map<String, List<ConfigOption>> selections = new LinkedHashMap<>();
        for (OptionGroup group : groups) {
            List<ConfigOption> chosen = choices.getOrDefault(group, List.of());
            if (!group.multiple() && chosen.size() != 1) {
                throw new ConfigurationException("Exactly one option must be chosen for '" + group.name() + "'.");
            }
            if (chosen.stream().distinct().count() != chosen.size()) {
                throw new ConfigurationException("The same option cannot be chosen twice in '" + group.name() + "'.");
            }
            selections.put(group.name(), chosen);
        }
        return new ProductConfiguration(selections);
    }

    public boolean acceptsConfiguration(ProductConfiguration configuration) {
        if (configuration == null) {
            return false;
        }
        Set<String> expected = getOptionGroups().stream().map(OptionGroup::name).collect(Collectors.toSet());
        if (!configuration.selections().keySet().equals(expected)) {
            return false;
        }
        return getOptionGroups().stream().allMatch(group -> group.multiple()
                || configuration.selections().get(group.name()).size() == 1);
    }
}
