package discount;

import model.CartItem;
import model.Discount;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Percentage off the whole order when its value reaches {@code threshold}. */
public class OrderValueDiscountPolicy implements DiscountPolicy {
    private final BigDecimal threshold;
    private final int percent;

    public OrderValueDiscountPolicy(BigDecimal threshold, int percent) {
        if (threshold == null || threshold.signum() <= 0) {
            throw new IllegalArgumentException("Threshold must be positive.");
        }
        Money.requirePercent(percent);
        this.threshold = threshold;
        this.percent = percent;
    }

    @Override
    public Optional<Discount> evaluate(List<CartItem> items) {
        BigDecimal total = items.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(threshold) < 0) {
            return Optional.empty();
        }
        return Optional.of(new Discount(
                "Order value discount " + percent + "% (orders from " + threshold.toPlainString() + " PLN)",
                Money.percentOf(total, percent)));
    }
}
