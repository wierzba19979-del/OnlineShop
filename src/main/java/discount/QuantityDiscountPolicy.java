package discount;

import model.CartItem;
import model.Discount;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Percentage off every cart line in which at least {@code minQuantity} pieces are bought. */
public class QuantityDiscountPolicy implements DiscountPolicy {
    private final int minQuantity;
    private final int percent;

    public QuantityDiscountPolicy(int minQuantity, int percent) {
        if (minQuantity <= 1) {
            throw new IllegalArgumentException("Minimum quantity must be greater than 1.");
        }
        Money.requirePercent(percent);
        this.minQuantity = minQuantity;
        this.percent = percent;
    }

    @Override
    public Optional<Discount> evaluate(List<CartItem> items) {
        BigDecimal base = items.stream()
                .filter(item -> item.getQuantity() >= minQuantity)
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal amount = Money.percentOf(base, percent);
        if (amount.signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Discount(
                "Quantity discount " + percent + "% (" + minQuantity + "+ pcs of one item)", amount));
    }
}
