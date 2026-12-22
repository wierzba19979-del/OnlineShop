package model;

import exception.ConfigurationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProductConfigurationTest {

    private static ConfigOption option(String name, String price) {
        return new ConfigOption(name, new BigDecimal(price));
    }

    private static Computer computer() {
        return Computer.builder().name("PC").price(new BigDecimal("4000.00")).availableQuantity(5).build();
    }

    private static Smartphone smartphone() {
        return Smartphone.builder().name("Phone").price(new BigDecimal("3000.00")).availableQuantity(5).build();
    }

    @Test
    void configureBuildsConfigurationWithAllDeclaredGroups() {
        Map<OptionGroup, List<ConfigOption>> choices = new LinkedHashMap<>();
        choices.put(Computer.PROCESSOR, List.of(option("Intel Core i7", "999")));
        choices.put(Computer.RAM, List.of(option("32 GB", "600")));

        ProductConfiguration configuration = computer().configure(choices);

        assertEquals(new BigDecimal("1599.00"), configuration.extraPrice());
        assertEquals("Processor: Intel Core i7, RAM: 32 GB", configuration.describe());
    }

    @Test
    void multipleChoiceGroupMayBeEmptyOrHaveManyOptions() {
        Map<OptionGroup, List<ConfigOption>> choices = new LinkedHashMap<>();
        choices.put(Smartphone.COLOR, List.of(option("Midnight Black", "0")));
        choices.put(Smartphone.BATTERY, List.of(option("5000 mAh", "350")));

        ProductConfiguration none = smartphone().configure(choices);
        choices.put(Smartphone.ACCESSORIES, List.of(option("Case", "50"), option("Earbuds", "250")));
        ProductConfiguration two = smartphone().configure(choices);

        assertEquals(new BigDecimal("350.00"), none.extraPrice());
        assertEquals(new BigDecimal("650.00"), two.extraPrice());
        assertTrue(none.describe().contains("Accessories: none"));
    }

    @Test
    void configureRejectsMissingOrDoubledSingleChoice() {
        Map<OptionGroup, List<ConfigOption>> missing = Map.of(Computer.PROCESSOR, List.of(option("i7", "1")));
        Map<OptionGroup, List<ConfigOption>> doubled = Map.of(
                Computer.PROCESSOR, List.of(option("i7", "1"), option("i9", "2")),
                Computer.RAM, List.of(option("16 GB", "0")));

        assertThrows(ConfigurationException.class, () -> computer().configure(missing));
        assertThrows(ConfigurationException.class, () -> computer().configure(doubled));
    }

    @Test
    void configureRejectsForeignGroupAndDuplicatedOption() {
        Map<OptionGroup, List<ConfigOption>> foreign = Map.of(
                Computer.PROCESSOR, List.of(option("i7", "1")),
                Computer.RAM, List.of(option("16 GB", "0")),
                Smartphone.COLOR, List.of(option("Black", "0")));
        Map<OptionGroup, List<ConfigOption>> duplicated = Map.of(
                Smartphone.COLOR, List.of(option("Black", "0")),
                Smartphone.BATTERY, List.of(option("5000 mAh", "1")),
                Smartphone.ACCESSORIES, List.of(option("Case", "50"), option("Case", "50")));

        assertThrows(ConfigurationException.class, () -> computer().configure(foreign));
        assertThrows(ConfigurationException.class, () -> smartphone().configure(duplicated));
        assertThrows(ConfigurationException.class, () -> computer().configure(null));
    }

    @Test
    void productWithoutOptionGroupsOnlyAcceptsEmptyConfiguration() {
        Electronics headphones = Electronics.builder().name("Headphones")
                .price(new BigDecimal("300.00")).availableQuantity(1).build();

        assertTrue(headphones.getOptionGroups().isEmpty());
        assertTrue(headphones.acceptsConfiguration(ProductConfiguration.none()));
        assertFalse(headphones.acceptsConfiguration(null));
        assertFalse(computer().acceptsConfiguration(ProductConfiguration.none()));
    }

    @Test
    void configurationOfOtherProductTypeIsNotAccepted() {
        ProductConfiguration forPhone = smartphone().configure(Map.of(
                Smartphone.COLOR, List.of(option("Black", "0")),
                Smartphone.BATTERY, List.of(option("5000 mAh", "350"))));

        assertTrue(smartphone().acceptsConfiguration(forPhone));
        assertFalse(computer().acceptsConfiguration(forPhone));
    }

    @Test
    void equalChoicesGiveEqualConfigurationsRegardlessOfOrder() {
        ProductConfiguration a = smartphone().configure(Map.of(
                Smartphone.COLOR, List.of(option("Black", "0")),
                Smartphone.BATTERY, List.of(option("5000 mAh", "350")),
                Smartphone.ACCESSORIES, List.of(option("Case", "50"), option("Earbuds", "250"))));
        ProductConfiguration b = smartphone().configure(Map.of(
                Smartphone.COLOR, List.of(option("Black", "0")),
                Smartphone.BATTERY, List.of(option("5000 mAh", "350")),
                Smartphone.ACCESSORIES, List.of(option("Earbuds", "250"), option("Case", "50"))));

        assertEquals(a, b);
        assertEquals(a.describe(), b.describe());
    }
}
