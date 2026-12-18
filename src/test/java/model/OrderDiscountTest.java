package model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.InvoiceGenerator;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderDiscountTest {
    private static final Customer CUSTOMER = new Customer("Jan Kowalski", "jan@example.com", "ul. Testowa 1");
    private Computer computer;
    private Electronics headphones;
    private List<CartItem> items;

    @BeforeEach
    void setUp() {
        computer = Computer.builder().name("PC").price(new BigDecimal("1000.00")).availableQuantity(50).build();
        headphones = Electronics.builder().name("Headphones").price(new BigDecimal("1000.00")).availableQuantity(50).build();
        items = List.of(new CartItem(computer, 2, ProductConfiguration.none(), computer.getPrice()));   // 2000.00
    }

    private static Discount discount(String amount) {
        return new Discount("Test discount", new BigDecimal(amount));
    }

    @Test
    void orderWithoutDiscountsKeepsTheOldBehaviour() {
        Order order = new Order(1, CUSTOMER, items, new BigDecimal("2000.00"));

        assertTrue(order.getDiscounts().isEmpty());
        assertEquals(new BigDecimal("2000.00"), order.getSubtotal());
        assertEquals(new BigDecimal("2000.00"), order.getTotalAmount());
    }

    @Test
    void totalAmountIsTheSubtotalMinusDiscounts() {
        Order order = new Order(1, CUSTOMER, items, List.of(discount("100.00"), discount("50.00")),
                new BigDecimal("1850.00"));

        assertEquals(new BigDecimal("2000.00"), order.getSubtotal());
        assertEquals(new BigDecimal("1850.00"), order.getTotalAmount());
        assertEquals(2, order.getDiscounts().size());
    }

    @Test
    void totalThatIgnoresDiscountsIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Order(1, CUSTOMER, items, List.of(discount("100.00")), new BigDecimal("2000.00")));
    }

    @Test
    void discountsAboveTheValueOfTheItemsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Order(1, CUSTOMER, items, List.of(discount("2500.00")), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new Order(1, CUSTOMER, items, null, new BigDecimal("2000.00")));
    }

    @Test
    void discountsListCannotBeChangedFromOutside() {
        Order order = new Order(1, CUSTOMER, items, List.of(discount("100.00")), new BigDecimal("1900.00"));

        assertThrows(UnsupportedOperationException.class, () -> order.getDiscounts().add(discount("1.00")));
    }

    @Test
    void cartPlacesOrderWithDiscountsSubtracted() {
        Cart cart = new Cart();
        cart.addProduct(headphones, 2, ProductConfiguration.none());

        Order order = cart.placeOrder(5, CUSTOMER, List.of(discount("200.00")));

        assertEquals(new BigDecimal("1800.00"), order.getTotalAmount());
        assertEquals(new BigDecimal("2000.00"), cart.calculateTotal());
        assertEquals(1, order.getDiscounts().size());
    }

    @Test
    void cartWithoutDiscountsPlacesOrderAtFullPrice() {
        Cart cart = new Cart();
        cart.addProduct(headphones, 2, ProductConfiguration.none());

        assertEquals(new BigDecimal("2000.00"), cart.placeOrder(5, CUSTOMER).getTotalAmount());
    }

    @Test
    void invoiceShowsSubtotalDiscountsAndFinalAmount() {
        Order order = new Order(1, CUSTOMER, items, List.of(discount("100.00")), new BigDecimal("1900.00"));

        String invoice = new InvoiceGenerator().generate(order);

        assertTrue(invoice.contains("Subtotal:     2000.00 PLN"));
        assertTrue(invoice.contains("Test discount: -100.00 PLN"));
        assertTrue(invoice.contains("TOTAL AMOUNT: 1900.00 PLN"));
    }

    @Test
    void invoiceWithoutDiscountsHasNoSubtotalLine() {
        Order order = new Order(1, CUSTOMER, items, new BigDecimal("2000.00"));

        String invoice = new InvoiceGenerator().generate(order);

        assertTrue(!invoice.contains("Subtotal"));
        assertTrue(invoice.contains("TOTAL AMOUNT: 2000.00 PLN"));
    }
}
