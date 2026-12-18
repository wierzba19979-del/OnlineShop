package discount;

import model.CartItem;
import model.Discount;
import model.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Promotion: percentage off every product of one category (for example all {@code Electronics}). */
public class CategoryPromotionPolicy implements DiscountPolicy {
    private final Class<? extends Product> category;
    private final int percent;

    public CategoryPromotionPolicy(Class<? extends Product> category, int percent) {
        if (category == null) {
            throw new IllegalArgumentException("Category cannot be null.");
        }
        Money.requirePercent(percent);
        this.category = category;
        this.percent = percent;
    }

    @Override
    public Optional<Discount> evaluate(List<CartItem> items) {
        BigDecimal base = items.stream()
                .filter(item -> category.isInstance(item.getProduct()))
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal amount = Money.percentOf(base, percent);
        if (amount.signum() <= 0) {
            return Optional.empty();
        }
        return Optional.of(new Discount(
                category.getSimpleName() + " promotion " + percent + "%", amount));
    }
}
