package service;

import model.CartItem;
import model.Computer;
import model.ConfigOption;
import model.Customer;
import model.Order;
import model.ProductConfiguration;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class InvoiceGeneratorTest {

    private static Computer laptop() {
        return Computer.builder().id(1L).name("Dell XPS 15")
                .price(new BigDecimal("4500.00")).availableQuantity(5).build();
    }

    @Test
    void invoiceShowsUnitPriceWithConfigurationNotTheBasePrice() {
        Computer laptop = laptop();
        ProductConfiguration configuration = laptop.configure(Map.of(
                Computer.PROCESSOR, List.of(new ConfigOption("Intel Core i7", new BigDecimal("999"))),
                Computer.RAM, List.of(new ConfigOption("16 GB", new BigDecimal("300")))));
        CartItem item = new CartItem(laptop, 2, configuration, new BigDecimal("5799.00"));
        Order order = new Order(7L, new Customer("Jan Kowalski", "jan@example.com", "ul. Testowa 1"),
                List.of(item), new BigDecimal("11598.00"));

        String invoice = new InvoiceGenerator().generate(order);

        assertTrue(invoice.contains("2 x 5799.00 PLN = 11598.00 PLN"), invoice);
        assertFalse(invoice.contains("4500.00"), invoice);
        assertTrue(invoice.contains("Dell XPS 15 [Processor: Intel Core i7, RAM: 16 GB]"), invoice);
        assertTrue(invoice.contains("TOTAL AMOUNT: 11598.00 PLN"), invoice);
    }

    @Test
    void invoiceKeepsTheNameFromTheMomentOfPurchase() {
        Computer laptop = laptop();
        Order order = new Order(1L, new Customer("Jan Kowalski", "jan@example.com", "ul. Testowa 1"),
                List.of(new CartItem(laptop, 1, ProductConfiguration.none(), new BigDecimal("4500.00"))),
                new BigDecimal("4500.00"));

        laptop.setName("Renamed");

        assertTrue(new InvoiceGenerator().generate(order).contains("Dell XPS 15"));
    }
}