package model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.InvoiceGenerator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderTimeTest {
    private static final Customer CUSTOMER = new Customer("Jan Kowalski", "jan@example.com", "ul. Testowa 1");
    private static final Instant WINTER = Instant.parse("2026-12-18T10:12:34Z");
    private static final Instant SUMMER = Instant.parse("2026-07-01T10:00:00Z");

    private Electronics headphones;
    private List<CartItem> items;

    @BeforeEach
    void setUp() {
        headphones = Electronics.builder().name("Headphones").price(new BigDecimal("200.00")).availableQuantity(10).build();
        items = List.of(new CartItem(headphones, 1, ProductConfiguration.none(), headphones.getPrice()));
    }

    private static Clock fixed(Instant instant, ZoneId zone) {
        return Clock.fixed(instant, zone);
    }

    private Order orderAt(Instant instant) {
        return new Order(1, CUSTOMER, items, List.of(), new BigDecimal("200.00"), instant);
    }

    @Test
    void cartStampsTheOrderWithTheInjectedClock() {
        Cart cart = new Cart(fixed(WINTER, ZoneOffset.UTC));
        cart.addProduct(headphones, 1, ProductConfiguration.none());

        Order order = cart.placeOrder(1, CUSTOMER);

        assertEquals(WINTER, order.getOrderDate());
    }

    @Test
    void theMomentDoesNotDependOnTheZoneOfTheClock() {
        Cart inWarsaw = new Cart(fixed(WINTER, ZoneId.of("Europe/Warsaw")));
        Cart inTokyo = new Cart(fixed(WINTER, ZoneId.of("Asia/Tokyo")));
        inWarsaw.addProduct(headphones, 1, ProductConfiguration.none());
        inTokyo.addProduct(headphones, 1, ProductConfiguration.none());

        assertEquals(inWarsaw.placeOrder(1, CUSTOMER).getOrderDate(), inTokyo.placeOrder(2, CUSTOMER).getOrderDate());
    }

    @Test
    void formattedOrderDateIsUtcIsoToTheSecond() {
        Order order = orderAt(Instant.parse("2026-12-18T10:12:34.987654Z"));

        assertEquals("2026-12-18T10:12:34Z", order.getFormattedOrderDate());
    }

    @Test
    void orderWithoutExplicitDateGetsTheCurrentMoment() {
        Instant before = Instant.now();
        Order order = new Order(1, CUSTOMER, items, new BigDecimal("200.00"));
        Instant after = Instant.now();

        assertTrue(!order.getOrderDate().isBefore(before) && !order.getOrderDate().isAfter(after));
    }

    @Test
    void nullDateOrClockIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Order(1, CUSTOMER, items, List.of(), new BigDecimal("200.00"), null));
        assertThrows(IllegalArgumentException.class, () -> new Cart(null));
    }

    @Test
    void invoiceShowsWinterTimeInWarsaw() {
        String invoice = new InvoiceGenerator(ZoneId.of("Europe/Warsaw")).generate(orderAt(WINTER));

        assertTrue(invoice.contains("Date:        2026-12-18 11:12:34 CET"));
    }

    @Test
    void invoiceShowsSummerTimeInWarsaw() {
        String invoice = new InvoiceGenerator(ZoneId.of("Europe/Warsaw")).generate(orderAt(SUMMER));

        assertTrue(invoice.contains("Date:        2026-07-01 12:00:00 CEST"));
    }

    @Test
    void sameOrderLooksDifferentInAnotherZoneButIsTheSameMoment() {
        Order order = orderAt(WINTER);

        String utc = new InvoiceGenerator(ZoneOffset.UTC).generate(order);
        String newYork = new InvoiceGenerator(ZoneId.of("America/New_York")).generate(order);

        assertTrue(utc.contains("2026-12-18 10:12:34 Z"));
        assertTrue(newYork.contains("2026-12-18 05:12:34 EST"));
    }

    @Test
    void defaultInvoiceGeneratorUsesWarsawAndInvalidZoneIsRejected() {
        assertTrue(new InvoiceGenerator().generate(orderAt(WINTER)).contains("CET"));
        assertThrows(IllegalArgumentException.class, () -> new InvoiceGenerator(null));
    }
}
