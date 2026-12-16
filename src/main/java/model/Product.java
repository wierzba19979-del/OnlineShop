package model;

import exception.OutOfStockException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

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
}
