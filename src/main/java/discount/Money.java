package discount;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Helper for percentage calculations, so that every policy rounds the same way. */
final class Money {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Money() {
    }

    static BigDecimal percentOf(BigDecimal base, int percent) {
        return base.multiply(BigDecimal.valueOf(percent)).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    static void requirePercent(int percent) {
        if (percent <= 0 || percent > 100) {
            throw new IllegalArgumentException("Percent must be between 1 and 100.");
        }
    }
}
