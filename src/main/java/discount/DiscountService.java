package discount;

import model.CartItem;
import model.Discount;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Collects the discounts granted by all policies. The discounts add up, but never exceed
 * {@code maxTotalPercent} of the cart value: the discount that crosses the limit is shortened and the
 * following ones are dropped.
 */
public class DiscountService {
    private final List<DiscountPolicy> policies;
    private final int maxTotalPercent;

    public DiscountService(List<DiscountPolicy> policies, int maxTotalPercent) {
        if (policies == null) {
            throw new IllegalArgumentException("Policies cannot be null.");
        }
        Money.requirePercent(maxTotalPercent);
        this.policies = List.copyOf(policies);
        this.maxTotalPercent = maxTotalPercent;
    }

    public List<Discount> evaluate(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        BigDecimal subtotal = items.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal limit = Money.percentOf(subtotal, maxTotalPercent);
        BigDecimal granted = BigDecimal.ZERO;
        List<Discount> result = new ArrayList<>();
        for (DiscountPolicy policy : policies) {
            Optional<Discount> discount = policy.evaluate(items);
            if (discount.isEmpty()) {
                continue;
            }
            BigDecimal remaining = limit.subtract(granted);
            if (remaining.signum() <= 0) {
                break;
            }
            Discount current = discount.get();
            if (current.amount().compareTo(remaining) > 0) {
                current = new Discount(current.description() + " (limited to " + maxTotalPercent + "% in total)",
                        remaining);
            }
            result.add(current);
            granted = granted.add(current.amount());
        }
        return List.copyOf(result);
    }
}
