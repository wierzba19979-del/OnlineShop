package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** One selectable option, e.g. a processor, a RAM size or a color. Plain data - not an enum, so options can be read from a file. */
public record ConfigOption(String name, BigDecimal price) {

    public ConfigOption {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Option name cannot be empty.");
        }
        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException("Option price cannot be negative.");
        }
        name = name.trim();
        price = price.setScale(2, RoundingMode.HALF_UP);
    }
}
