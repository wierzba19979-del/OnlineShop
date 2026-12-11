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
@Setter
@ToString
public abstract class Product {
    private long id;
    private String name;
    private BigDecimal price;
    private int availableQuantity;

    public synchronized void decreaseStock(int quantity) {
        if (this.availableQuantity < quantity) {
            throw new OutOfStockException(this.name, this.availableQuantity, quantity);
        }
        this.availableQuantity -= quantity;
    }
}
