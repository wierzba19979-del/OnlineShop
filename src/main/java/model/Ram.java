package model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.math.BigDecimal;

@AllArgsConstructor
@Getter
public enum Ram {
    RAM_16GB(16, new BigDecimal("300")),
    RAM_32GB(32, new BigDecimal("600")),
    RAM_64GB(64, new BigDecimal("1100"));

    private final int sizeGb;
    private final BigDecimal price;
}
