package discount;

import model.CartItem;
import model.Discount;

import java.util.List;
import java.util.Optional;

/** One discount rule. Returns the discount it grants for the given cart lines, or nothing when it does not apply. */
public interface DiscountPolicy {

    Optional<Discount> evaluate(List<CartItem> items);
}
