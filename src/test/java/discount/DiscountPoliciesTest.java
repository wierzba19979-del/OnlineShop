package discount;

import model.CartItem;
import model.Computer;
import model.Discount;
import model.Electronics;
import model.Product;
import model.ProductConfiguration;
import model.Smartphone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscountPoliciesTest {
    private Computer computer;
    private Smartphone smartphone;
    private Electronics headphones;

    @BeforeEach
    void setUp() {
        computer = Computer.builder().name("PC").price(new BigDecimal("1000.00")).availableQuantity(50).build();
        smartphone = Smartphone.builder().name("Phone").price(new BigDecimal("2000.00")).availableQuantity(50).build();
        headphones = Electronics.builder().name("Headphones").price(new BigDecimal("200.00")).availableQuantity(50).build();
    }

    private static CartItem item(Product product, int quantity) {
        return new CartItem(product, quantity, ProductConfiguration.none(), product.getPrice());
    }

    @Test
    void quantityDiscountAppliesOnlyToLinesWithEnoughPieces() {
        QuantityDiscountPolicy policy = new QuantityDiscountPolicy(3, 10);

        Optional<Discount> discount = policy.evaluate(List.of(item(computer, 3), item(smartphone, 2)));

        assertTrue(discount.isPresent());
        assertEquals(new BigDecimal("300.00"), discount.get().amount());
    }

    @Test
    void quantityDiscountAppliesExactlyAtTheMinimumAndNotBelow() {
        QuantityDiscountPolicy policy = new QuantityDiscountPolicy(3, 10);

        assertTrue(policy.evaluate(List.of(item(computer, 3))).isPresent());
        assertTrue(policy.evaluate(List.of(item(computer, 2))).isEmpty());
    }

    @Test
    void quantityDiscountSumsAllQualifyingLines() {
        QuantityDiscountPolicy policy = new QuantityDiscountPolicy(2, 10);

        Discount discount = policy.evaluate(List.of(item(computer, 2), item(smartphone, 2))).orElseThrow();

        assertEquals(new BigDecimal("600.00"), discount.amount());
    }

    @Test
    void quantityDiscountRejectsNonsenseParameters() {
        assertThrows(IllegalArgumentException.class, () -> new QuantityDiscountPolicy(1, 10));
        assertThrows(IllegalArgumentException.class, () -> new QuantityDiscountPolicy(3, 0));
        assertThrows(IllegalArgumentException.class, () -> new QuantityDiscountPolicy(3, 101));
    }

    @Test
    void orderValueDiscountAppliesFromTheThreshold() {
        OrderValueDiscountPolicy policy = new OrderValueDiscountPolicy(new BigDecimal("5000"), 5);

        assertTrue(policy.evaluate(List.of(item(smartphone, 2))).isEmpty());
        Discount atThreshold = policy.evaluate(List.of(item(smartphone, 2), item(computer, 1))).orElseThrow();
        assertEquals(new BigDecimal("250.00"), atThreshold.amount());
        Discount above = policy.evaluate(List.of(item(smartphone, 3))).orElseThrow();
        assertEquals(new BigDecimal("300.00"), above.amount());
    }

    @Test
    void orderValueDiscountRejectsNonsenseParameters() {
        assertThrows(IllegalArgumentException.class, () -> new OrderValueDiscountPolicy(null, 5));
        assertThrows(IllegalArgumentException.class, () -> new OrderValueDiscountPolicy(BigDecimal.ZERO, 5));
        assertThrows(IllegalArgumentException.class, () -> new OrderValueDiscountPolicy(new BigDecimal("100"), 0));
    }

    @Test
    void categoryPromotionAppliesOnlyToTheChosenCategory() {
        CategoryPromotionPolicy policy = new CategoryPromotionPolicy(Electronics.class, 10);

        Discount discount = policy.evaluate(List.of(item(headphones, 2), item(computer, 1))).orElseThrow();

        assertEquals(new BigDecimal("40.00"), discount.amount());
    }

    @Test
    void categoryPromotionDoesNotApplyWhenCartHasNoProductOfTheCategory() {
        CategoryPromotionPolicy policy = new CategoryPromotionPolicy(Electronics.class, 10);

        assertTrue(policy.evaluate(List.of(item(computer, 1))).isEmpty());
    }

    @Test
    void amountsAreRoundedToTwoPlacesHalfUp() {
        Electronics cable = Electronics.builder().name("Cable").price(new BigDecimal("10.05")).availableQuantity(5).build();
        CategoryPromotionPolicy policy = new CategoryPromotionPolicy(Electronics.class, 10);

        Discount discount = policy.evaluate(List.of(item(cable, 1))).orElseThrow();

        assertEquals(new BigDecimal("1.01"), discount.amount());
    }

    @Test
    void categoryPromotionRejectsNonsenseParameters() {
        assertThrows(IllegalArgumentException.class, () -> new CategoryPromotionPolicy(null, 10));
        assertThrows(IllegalArgumentException.class, () -> new CategoryPromotionPolicy(Computer.class, 0));
    }

    @Test
    void discountRequiresDescriptionAndPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> new Discount(" ", BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new Discount(null, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new Discount("x", BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new Discount("x", null));
    }
}
