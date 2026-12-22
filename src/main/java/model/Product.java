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

/**
 * Base class of everything the shop sells. A product has an id (unique within its type), a name, a price and
 * the quantity in stock.
 * <p>
 * Stock changes are {@code synchronized}, so several order threads can reserve the same product safely.
 * Subclasses declare which options a customer can choose (see {@link #getOptionGroups()}); by default a product
 * has none.
 */
@SuperBuilder
@AllArgsConstructor
@Getter
@ToString
public abstract class Product {
    /** Id assigned by the product service, unique within one product type; {@code 0} means "not assigned yet". */
    private long id;
    @Setter
    private volatile String name;
    @Setter
    private volatile BigDecimal price;
    private volatile int availableQuantity;

    /**
     * Sets the stock level.
     *
     * @param availableQuantity new quantity in stock
     * @throws IllegalArgumentException if the quantity is negative
     */
    public synchronized void setAvailableQuantity(int availableQuantity) {
        if (availableQuantity < 0) {
            throw new IllegalArgumentException("Available quantity cannot be negative.");
        }
        this.availableQuantity = availableQuantity;
    }

    /**
     * Gives the product its id. Called once by the product service when the product is added to the shop.
     *
     * @param id the new id
     * @throws IllegalStateException if the product already has an id
     */
    public synchronized void assignId(long id) {
        if (this.id != 0) {
            throw new IllegalStateException("Product already has an id.");
        }
        this.id = id;
    }

    /**
     * Tells whether {@code other} is the same product: the same class and the same id. Ids are only unique within
     * one type, so the id alone is not enough.
     *
     * @param other product to compare with, may be {@code null}
     * @return {@code true} if both refer to the same product
     */
    public boolean isSameProductAs(Product other) {
        return other != null && getClass() == other.getClass() && id == other.id;
    }

    /**
     * Takes {@code quantity} pieces out of the stock (used when an order reserves its items).
     *
     * @param quantity number of pieces, must be positive
     * @throws IllegalArgumentException if the quantity is not positive
     * @throws OutOfStockException if fewer pieces are available; the stock is left unchanged
     */
    public synchronized void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        if (this.availableQuantity < quantity) {
            throw new OutOfStockException(this.name, this.availableQuantity, quantity);
        }
        this.availableQuantity -= quantity;
    }

    /**
     * Puts {@code quantity} pieces back into the stock (used when an order is rolled back).
     *
     * @param quantity number of pieces, must be positive
     * @throws IllegalArgumentException if the quantity is not positive
     * @throws ArithmeticException if the stock would overflow
     */
    public synchronized void increaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        this.availableQuantity = Math.addExact(this.availableQuantity, quantity);
    }

    /**
     * Option groups the customer must (or may) choose from before buying, e.g. processor and RAM for a computer.
     *
     * @return the groups in the order they are asked about; empty if the product cannot be configured
     */
    public List<OptionGroup> getOptionGroups() {
        return List.of();
    }

    /**
     * Builds a configuration from the customer's choices and checks that they fit this product: only known groups,
     * exactly one option in a single-choice group, no option chosen twice. A group that allows several options
     * may be left empty.
     *
     * @param choices chosen options per option group
     * @return the validated, immutable configuration
     * @throws ConfigurationException if the choices do not fit the product
     */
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

    /**
     * Checks whether the configuration contains exactly this product's option groups and one option in each
     * single-choice group. Does not check prices or whether the options still exist.
     *
     * @param configuration configuration to check, may be {@code null}
     * @return {@code true} if the product can be bought with this configuration
     */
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
