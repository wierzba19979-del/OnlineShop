package model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@AllArgsConstructor
@Getter
public enum Processor {
    I5("Intel Core i5", new BigDecimal("599")),
    I7("Intel Core i7", new BigDecimal("999")),
    I9("Intel Core i9", new BigDecimal("2599"));

    private final String displayName;
    private final BigDecimal price;
}
