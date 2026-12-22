package discount;

import model.CartItem;
import model.Computer;
import model.Discount;
import model.Product;
import model.ProductConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscountServiceTest {
    private Computer computer;

    @BeforeEach
    void setUp() {
        computer = Computer.builder().name("PC").price(new BigDecimal("1000.00")).availableQuantity(50).build();
    }

    private static CartItem item(Product product, int quantity) {
        return new CartItem(product, quantity, ProductConfiguration.none(), product.getPrice());
    }

    private static DiscountPolicy fixed(String description, String amount) {
        return items -> Optional.of(new Discount(description, new BigDecimal(amount)));
    }

    @Test
    void withoutPoliciesOrItemsThereAreNoDiscounts() {
        assertTrue(new DiscountService(List.of(), 30).evaluate(List.of(item(computer, 1))).isEmpty());
        assertTrue(new DiscountService(List.of(fixed("a", "10")), 30).evaluate(List.of()).isEmpty());
        assertTrue(new DiscountService(List.of(fixed("a", "10")), 30).evaluate(null).isEmpty());
    }

    @Test
    void discountsFromAllApplicablePoliciesAreCollectedInPolicyOrder() {
        DiscountPolicy none = items -> Optional.empty();
        DiscountService service = new DiscountService(List.of(fixed("first", "10"), none, fixed("second", "20")), 30);

        List<Discount> discounts = service.evaluate(List.of(item(computer, 1)));

        assertEquals(List.of("first", "second"), discounts.stream().map(Discount::description).toList());
    }

    @Test
    void realPoliciesStackUntilTheLimit() {
        DiscountService service = new DiscountService(List.of(
                new QuantityDiscountPolicy(3, 10),
                new OrderValueDiscountPolicy(new BigDecimal("5000"), 5),
                new CategoryPromotionPolicy(Computer.class, 50),
                fixed("never reached", "1")), 30);

        List<Discount> discounts = service.evaluate(List.of(item(computer, 6)));   // 6000 PLN, limit 1800

        assertEquals(3, discounts.size());
        assertEquals(new BigDecimal("600.00"), discounts.get(0).amount());
        assertEquals(new BigDecimal("300.00"), discounts.get(1).amount());
        assertEquals(new BigDecimal("900.00"), discounts.get(2).amount());
        assertTrue(discounts.get(2).description().contains("limited"));
        BigDecimal total = discounts.stream().map(Discount::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("1800.00"), total);
    }

    @Test
    void discountsExactlyAtTheLimitAreNotShortened() {
        DiscountService service = new DiscountService(List.of(fixed("a", "150.00"), fixed("b", "150.00")), 30);

        List<Discount> discounts = service.evaluate(List.of(item(computer, 1)));   // limit 300.00

        assertEquals(2, discounts.size());
        assertEquals(new BigDecimal("150.00"), discounts.get(1).amount());
        assertTrue(!discounts.get(1).description().contains("limited"));
    }

    @Test
    void invalidConfigurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new DiscountService(null, 30));
        assertThrows(IllegalArgumentException.class, () -> new DiscountService(List.of(), 0));
        assertThrows(IllegalArgumentException.class, () -> new DiscountService(List.of(), 101));
    }
}
