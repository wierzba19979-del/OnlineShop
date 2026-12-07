package model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@AllArgsConstructor
@Getter
public enum Accessory {
    CASE("Protective Case", new BigDecimal("50")),
    SCREEN_PROTECTOR("Tempered Glass Screen Protector", new BigDecimal("40")),
    FAST_CHARGER("65W Fast Charger", new BigDecimal("120")),
    EARBUDS("Wireless Earbuds", new BigDecimal("250"));

    private final String displayName;
    private final BigDecimal price;
}
