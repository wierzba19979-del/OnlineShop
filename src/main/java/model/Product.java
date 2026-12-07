package model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@SuperBuilder
@AllArgsConstructor
@Getter
@Setter
public abstract class Product {
    private long id;
    private String name;
    private BigDecimal price;
    private int availableQuantity;
}
