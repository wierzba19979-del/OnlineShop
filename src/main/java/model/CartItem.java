package model;

import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Map;

@Getter
@ToString
public class CartItem {
    private final Product product;
    private int quantity;
    private final Map<String, String> configuration;
    private final BigDecimal unitPrice;

    public CartItem(Product product, int quantity, Map<String, String> configuration, BigDecimal unitPrice) {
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
        this.quantity = quantity;
        this.configuration = Map.copyOf(configuration);
        this.unitPrice = unitPrice;
    }

    public CartItem(CartItem other) {
        this(
                other.getProduct(),
                other.getQuantity(),
                other.getConfiguration(),
                other.getUnitPrice()
        );
    }

    void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        this.quantity = quantity;
    }

    public BigDecimal getTotalPrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
