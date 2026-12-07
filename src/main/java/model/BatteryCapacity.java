package model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@AllArgsConstructor
@Getter
public enum BatteryCapacity {
    STANDARD_4000(4000, new BigDecimal("200")),
    EXTENDED_5000(5000, new BigDecimal("350")),
    PRO_6000(6000, new BigDecimal("500"));

    private final int capacityMah;
    private final BigDecimal price;
}
