package model;

import exception.ConfigurationException;
import exception.OutOfStockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CartTest {

    private Cart cart;
    private Computer computer;
    private Smartphone smartphone;

    @BeforeEach
    void setUp() {
        cart = new Cart();
        computer = Computer.builder().id(1L).name("PC")
                .price(new BigDecimal("1000.00")).availableQuantity(5).build();
        smartphone = Smartphone.builder().id(1L).name("Phone")
                .price(new BigDecimal("2000.00")).availableQuantity(5).build();
    }

    /** Valid configuration with the given extra price on the first single-choice group, zero elsewhere. */
    private static ProductConfiguration configurationFor(Product product, String extraPrice) {
        Map<OptionGroup, List<ConfigOption>> choices = new LinkedHashMap<>();
        boolean first = true;
        for (OptionGroup group : product.getOptionGroups()) {
            if (group.multiple()) {
                choices.put(group, List.of());
            } else {
                String price = first ? extraPrice : "0";
                choices.put(group, List.of(new ConfigOption("Choice " + price, new BigDecimal(price))));
                first = false;
            }
        }
        return product.configure(choices);
    }

    @Test
    void unitPriceIsBasePricePlusConfigurationExtras() {
        cart.addProduct(computer, 2, configurationFor(computer, "500"));

        CartItem item = cart.getItems().get(0);

        assertEquals(new BigDecimal("1500.00"), item.getUnitPrice());
        assertEquals(new BigDecimal("3000.00"), item.getTotalPrice());
        assertEquals(new BigDecimal("3000.00"), cart.calculateTotal());
    }

    @Test
    void productsWithTheSameIdButDifferentTypesAreSeparateItems() {
        cart.addProduct(computer, 1, configurationFor(computer, "0"));
        cart.addProduct(smartphone, 1, configurationFor(smartphone, "0"));

        assertEquals(2, cart.getItems().size());
        assertEquals(new BigDecimal("3000.00"), cart.calculateTotal());
    }

    @Test
    void sameProductWithSameConfigurationMergesQuantities() {
        cart.addProduct(computer, 1, configurationFor(computer, "100"));
        cart.addProduct(computer, 2, configurationFor(computer, "100"));

        assertEquals(1, cart.getItems().size());
        assertEquals(3, cart.getItems().get(0).getQuantity());
    }

    @Test
    void sameProductWithDifferentConfigurationIsASeparateLine() {
        cart.addProduct(computer, 1, configurationFor(computer, "100"));
        cart.addProduct(computer, 1, configurationFor(computer, "200"));

        assertEquals(2, cart.getItems().size());
    }

    @Test
    void invalidConfigurationIsRejectedAndNothingIsAdded() {
        assertThrows(ConfigurationException.class,
                () -> cart.addProduct(computer, 1, ProductConfiguration.none()));
        assertThrows(ConfigurationException.class, () -> cart.addProduct(computer, 1, null));
        assertThrows(ConfigurationException.class,
                () -> cart.addProduct(computer, 1, configurationFor(smartphone, "0")));
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void stockLimitIsCheckedPerProductAcrossConfigurations() {
        cart.addProduct(computer, 3, configurationFor(computer, "100"));

        assertThrows(OutOfStockException.class,
                () -> cart.addProduct(computer, 3, configurationFor(computer, "200")));
        cart.addProduct(smartphone, 5, configurationFor(smartphone, "0"));
    }

    @Test
    void updateQuantityDoesNotCountItemsOfAnotherTypeWithTheSameId() {
        cart.addProduct(computer, 3, configurationFor(computer, "0"));
        cart.addProduct(smartphone, 3, configurationFor(smartphone, "0"));

        cart.updateQuantity(0, 5);

        assertEquals(5, cart.getItems().get(0).getQuantity());
    }

    @Test
    void sameProductWithDifferentOptionsOfEqualPriceIsASeparateLine() {
        ProductConfiguration intel = computer.configure(Map.of(
                Computer.PROCESSOR, List.of(new ConfigOption("Intel Core i7", new BigDecimal("900"))),
                Computer.RAM, List.of(new ConfigOption("16 GB", BigDecimal.ZERO))));
        ProductConfiguration amd = computer.configure(Map.of(
                Computer.PROCESSOR, List.of(new ConfigOption("AMD Ryzen 7", new BigDecimal("900"))),
                Computer.RAM, List.of(new ConfigOption("16 GB", BigDecimal.ZERO))));

        cart.addProduct(computer, 1, intel);
        cart.addProduct(computer, 1, amd);

        assertEquals(2, cart.getItems().size());
        assertEquals(cart.getItems().get(0).getUnitPrice(), cart.getItems().get(1).getUnitPrice());
    }

    @Test
    void descriptionContainsNameAndChosenOptions() {
        cart.addProduct(computer, 1, configurationFor(computer, "100"));

        String description = cart.getItems().get(0).getDescription();

        assertTrue(description.startsWith("PC ["));
        assertTrue(description.contains("Processor: Choice 100"));
    }

    @Test
    void ensureAvailableCountsPiecesAlreadyInTheCart() {
        cart.addProduct(computer, 3, configurationFor(computer, "0"));

        cart.ensureAvailable(computer, 2);
        assertThrows(OutOfStockException.class, () -> cart.ensureAvailable(computer, 3));
    }

    @Test
    void ensureAvailableDoesNotCountSameIdOfAnotherType() {
        cart.addProduct(smartphone, 5, configurationFor(smartphone, "0"));

        cart.ensureAvailable(computer, 5);
    }

    @Test
    void ensureAvailableDoesNotChangeTheCart() {
        cart.ensureAvailable(computer, 5);

        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void electronicsWithoutOptionsUseEmptyConfiguration() {
        Electronics headphones = Electronics.builder().id(1L).name("Headphones")
                .price(new BigDecimal("300.00")).availableQuantity(2).build();

        cart.addProduct(headphones, 1, ProductConfiguration.none());

        assertEquals("Headphones", cart.getItems().get(0).getDescription());
        assertEquals(new BigDecimal("300.00"), cart.getItems().get(0).getUnitPrice());
    }
}
