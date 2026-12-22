package model;

import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * One line of a cart or an order: a product, the chosen configuration, the quantity and the unit price.
 * <p>
 * The unit price (base price plus options) and the product name are copied when the line is created, so a later
 * change of the product does not change an existing cart line or order.
 */
@Getter
@ToString
public class CartItem {
    private final Product product;
    private final String productName;
    private int quantity;
    private final ProductConfiguration configuration;
    private final BigDecimal unitPrice;

    /**
     * Creates a cart line.
     *
     * @param product       the product, must not be {@code null}
     * @param quantity      number of pieces, must be positive
     * @param configuration chosen options, must not be {@code null} (use {@link ProductConfiguration#none()})
     * @param unitPrice     price of one piece including options, must not be negative
     * @param productName   name of the product at the time of purchase
     * @throws IllegalArgumentException if any argument is invalid
     */
    public CartItem(Product product, int quantity, ProductConfiguration configuration, BigDecimal unitPrice, String productName) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        if (configuration == null) {
            throw new IllegalArgumentException("Configuration cannot be null.");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Unit price cannot be negative.");
        }
        this.product = product;
        this.productName = productName;
        this.quantity = quantity;
        this.configuration = configuration;
        this.unitPrice = unitPrice;
    }

    /** Copy constructor; the copy has its own quantity and keeps the name and price of the original. */
    public CartItem(CartItem other) {
        this(
                other.getProduct(),
                other.getQuantity(),
                other.getConfiguration(),
                other.getUnitPrice(),
                other.productName
        );
    }

    public CartItem(Product product, int quantity, ProductConfiguration configuration, BigDecimal unitPrice) {
        this(product, quantity, configuration, unitPrice, product == null ? null : product.getName());
    }

    void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        this.quantity = quantity;
    }

    /**
     * Name of the product, followed by its configuration in brackets when there is one.
     *
     * @return text shown to the customer, e.g. {@code Dell XPS 15 [Processor: Intel Core i7, RAM: 16 GB]}
     */
    public String getDescription() {
        return configuration.isEmpty() ? productName : productName + " [" + configuration.describe() + "]";
    }

    /** @return unit price multiplied by the quantity */
    public BigDecimal getTotalPrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
