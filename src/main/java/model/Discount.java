package model;

import java.math.BigDecimal;

/** One discount applied to an order: what it is for and how much it takes off the price. */
public record Discount(String description, BigDecimal amount) {

    public Discount {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Discount description cannot be blank.");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Discount amount must be positive.");
        }
    }
}
