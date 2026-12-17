package model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CartItemTest {

    private static Computer laptop() {
        return Computer.builder().id(1L).name("Dell XPS 15")
                .price(new BigDecimal("4500.00")).availableQuantity(5).build();
    }

    private static Smartphone phone() {
        return Smartphone.builder().id(1L).name("Galaxy")
                .price(new BigDecimal("3000.00")).availableQuantity(5).build();
    }

    private static ConfigOption option(String name, String price) {
        return new ConfigOption(name, new BigDecimal(price));
    }

    private static ProductConfiguration laptopConfiguration() {
        return laptop().configure(Map.of(
                Computer.PROCESSOR, List.of(option("Intel Core i7", "999")),
                Computer.RAM, List.of(option("16 GB", "300"))));
    }

    @Test
    void descriptionListsGroupsInTheOrderDeclaredByTheProduct() {
        CartItem item = new CartItem(laptop(), 1, laptopConfiguration(), new BigDecimal("5799.00"));

        assertEquals("Dell XPS 15 [Processor: Intel Core i7, RAM: 16 GB]", item.getDescription());
    }

    @Test
    void multipleChoiceOptionsAreListedAlphabeticallyRegardlessOfInputOrder() {
        ProductConfiguration first = phone().configure(Map.of(
                Smartphone.COLOR, List.of(option("Black", "0")),
                Smartphone.BATTERY, List.of(option("5000 mAh", "350")),
                Smartphone.ACCESSORIES, List.of(option("Wireless Earbuds", "250"), option("Case", "50"))));
        ProductConfiguration second = phone().configure(Map.of(
                Smartphone.COLOR, List.of(option("Black", "0")),
                Smartphone.BATTERY, List.of(option("5000 mAh", "350")),
                Smartphone.ACCESSORIES, List.of(option("Case", "50"), option("Wireless Earbuds", "250"))));

        CartItem a = new CartItem(phone(), 1, first, new BigDecimal("3650.00"));
        CartItem b = new CartItem(phone(), 1, second, new BigDecimal("3650.00"));

        assertEquals("Galaxy [Color: Black, Battery: 5000 mAh, Accessories: Case + Wireless Earbuds]", a.getDescription());
        assertEquals(a.getDescription(), b.getDescription());
    }

    @Test
    void itemWithoutConfigurationIsDescribedByNameOnly() {
        CartItem item = new CartItem(laptop(), 1, ProductConfiguration.none(), new BigDecimal("4500.00"));

        assertEquals("Dell XPS 15", item.getDescription());
    }

    @Test
    void itemRemembersTheNameFromTheMomentOfPurchase() {
        Computer laptop = laptop();
        CartItem item = new CartItem(laptop, 1, ProductConfiguration.none(), new BigDecimal("4500.00"));

        laptop.setName("Renamed");
        CartItem copy = new CartItem(item);

        assertEquals("Dell XPS 15", item.getDescription());
        assertEquals("Dell XPS 15", copy.getDescription());
    }

    @Test
    void copyKeepsQuantityPriceAndConfiguration() {
        CartItem item = new CartItem(laptop(), 2, laptopConfiguration(), new BigDecimal("5799.00"));

        CartItem copy = new CartItem(item);

        assertEquals(2, copy.getQuantity());
        assertEquals(new BigDecimal("5799.00"), copy.getUnitPrice());
        assertEquals(new BigDecimal("11598.00"), copy.getTotalPrice());
        assertEquals(item.getConfiguration(), copy.getConfiguration());
    }

    @Test
    void configurationCannotBeChangedAfterwards() {
        CartItem item = new CartItem(laptop(), 1, laptopConfiguration(), new BigDecimal("5799.00"));

        assertThrows(UnsupportedOperationException.class,
                () -> item.getConfiguration().selections().put("x", List.of()));
        assertThrows(UnsupportedOperationException.class,
                () -> item.getConfiguration().selections().get("Processor").add(option("y", "1")));
    }

    @Test
    void constructorRejectsInvalidArguments() {
        ProductConfiguration none = ProductConfiguration.none();
        BigDecimal price = new BigDecimal("1.00");

        assertThrows(IllegalArgumentException.class, () -> new CartItem(null, 1, none, price));
        assertThrows(IllegalArgumentException.class, () -> new CartItem(laptop(), 0, none, price));
        assertThrows(IllegalArgumentException.class, () -> new CartItem(laptop(), 1, null, price));
        assertThrows(IllegalArgumentException.class, () -> new CartItem(laptop(), 1, none, null));
        assertThrows(IllegalArgumentException.class, () -> new CartItem(laptop(), 1, none, new BigDecimal("-1")));
    }
}
