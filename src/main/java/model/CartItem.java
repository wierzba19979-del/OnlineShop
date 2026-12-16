package model;

import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Getter
@ToString
public class CartItem {
    private final Product product;
    private final String productName;
    private int quantity;
    private final Map<String, String> configuration;
    private final BigDecimal unitPrice;

    public CartItem(Product product, int quantity, Map<String, String> configuration, BigDecimal unitPrice, String productName) {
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
        this.configuration = Collections.unmodifiableMap(new TreeMap<>(configuration));
        this.unitPrice = unitPrice;
    }

    public CartItem(CartItem other) {
        this(
                other.getProduct(),
                other.getQuantity(),
                other.getConfiguration(),
                other.getUnitPrice(),
                other.productName
        );
    }

    public CartItem(Product product, int quantity, Map<String, String> configuration, BigDecimal unitPrice) {
        this(product, quantity, configuration, unitPrice, product == null ? null : product.getName());
    }

    void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
        this.quantity = quantity;
    }

    public String getDescription() {
        if (configuration.isEmpty()) {
            return productName;
        }
        String options = configuration.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining(", "));
        return productName + " [" + options + "]";
    }

    public BigDecimal getTotalPrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
