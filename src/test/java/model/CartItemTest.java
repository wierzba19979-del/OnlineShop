package model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CartItemTest {

    private static Computer laptop() {
        return Computer.builder().id(1L).name("Dell XPS 15")
                .price(new BigDecimal("4500.00")).availableQuantity(5).build();
    }

    @Test
    void descriptionListsConfigurationInStableAlphabeticalOrder() {
        Map<String, String> unordered = new LinkedHashMap<>();
        unordered.put("ram", "RAM_16GB");
        unordered.put("processor", "I7");
        CartItem item = new CartItem(laptop(), 1, unordered, new BigDecimal("5799.00"));

        assertEquals("Dell XPS 15 [processor: I7, ram: RAM_16GB]", item.getDescription());
    }

    @Test
    void descriptionOrderDoesNotDependOnTheInputMapImplementation() {
        Map<String, String> input = new LinkedHashMap<>();
        for (String key : new String[]{"zeta", "mu", "alpha", "omega", "beta", "kappa", "gamma"}) {
            input.put(key, "x");
        }
        CartItem item = new CartItem(laptop(), 1, input, new BigDecimal("1.00"));

        assertEquals("Dell XPS 15 [alpha: x, beta: x, gamma: x, kappa: x, mu: x, omega: x, zeta: x]", item.getDescription());
    }

    @Test
    void itemWithoutConfigurationIsDescribedByNameOnly() {
        CartItem item = new CartItem(laptop(), 1, Map.of(), new BigDecimal("4500.00"));
        assertEquals("Dell XPS 15", item.getDescription());
    }

    @Test
    void itemRemembersTheNameFromTheMomentOfPurchase() {
        Computer laptop = laptop();
        CartItem item = new CartItem(laptop, 1, Map.of(), new BigDecimal("4500.00"));
        CartItem copy = new CartItem(item);

        laptop.setName("Renamed");

        assertEquals("Dell XPS 15", item.getDescription());
        assertEquals("Dell XPS 15", copy.getDescription());
    }

    @Test
    void configurationCannotBeChangedAfterwards() {
        CartItem item = new CartItem(laptop(), 1, Map.of("ram", "RAM_16GB"), new BigDecimal("4800.00"));
        assertThrows(UnsupportedOperationException.class, () -> item.getConfiguration().put("x", "y"));
    }
}