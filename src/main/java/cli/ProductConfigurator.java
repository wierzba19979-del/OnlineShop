package cli;

import exception.ConfigurationException;
import model.ConfigOption;
import model.OptionGroup;
import model.Product;
import model.ProductConfiguration;
import service.ConfigOptionManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Console dialog in which the customer configures a product before adding it to the cart.
 * It is generic: it asks about every option group the product declares, using the options
 * currently stored in {@link ConfigOptionManager}.
 */
public class ProductConfigurator {
    private final Scanner scanner;
    private final ConfigOptionManager optionManager;

    /**
     * @param scanner       console input
     * @param optionManager source of the available options
     */
    public ProductConfigurator(Scanner scanner, ConfigOptionManager optionManager) {
        this.scanner = scanner;
        this.optionManager = optionManager;
    }

    /** Returns the chosen configuration; an empty one for products that have nothing to configure. */
    public ProductConfiguration configure(Product product) {
        List<OptionGroup> groups = product.getOptionGroups();
        if (groups.isEmpty()) {
            return ProductConfiguration.none();
        }
        System.out.println("=== Configuring: " + product.getName() + " ===");
        Map<OptionGroup, List<ConfigOption>> choices = new LinkedHashMap<>();
        for (OptionGroup group : groups) {
            List<ConfigOption> available = optionManager.getOptions(group);
            if (available.isEmpty() && !group.multiple()) {
                throw new ConfigurationException("No options available for '" + group.name()
                        + "'. Add some to the options file and restart the shop.");
            }
            choices.put(group, group.multiple() ? chooseMany(group, available) : List.of(chooseOne(group, available)));
        }
        ProductConfiguration configuration = product.configure(choices);
        System.out.println("\nConfiguration complete! " + product.getName() + " | " + configuration.describe()
                + " | Final price: " + product.getPrice().add(configuration.extraPrice()) + " PLN\n");
        return configuration;
    }

    private ConfigOption chooseOne(OptionGroup group, List<ConfigOption> available) {
        System.out.println("\nSelect " + group.name() + ":");
        printOptions(available);
        return available.get(readChoice(1, available.size()) - 1);
    }

    private List<ConfigOption> chooseMany(OptionGroup group, List<ConfigOption> available) {
        List<ConfigOption> remaining = new ArrayList<>(available);
        List<ConfigOption> chosen = new ArrayList<>();
        while (!remaining.isEmpty()) {
            System.out.println("\nSelect an item from " + group.name() + " to add (0 to finish):");
            printOptions(remaining);
            System.out.println("0. Done");
            int choice = readChoice(0, remaining.size());
            if (choice == 0) {
                break;
            }
            ConfigOption option = remaining.remove(choice - 1);
            chosen.add(option);
            System.out.println("Added: " + option.name());
        }
        return chosen;
    }

    private void printOptions(List<ConfigOption> options) {
        for (int i = 0; i < options.size(); i++) {
            System.out.println((i + 1) + ". " + options.get(i).name() + " (+" + options.get(i).price() + " PLN)");
        }
    }

    private int readChoice(int min, int max) {
        while (true) {
            System.out.print("Your choice: ");
            try {
                int choice = Integer.parseInt(scanner.nextLine().trim());
                if (choice >= min && choice <= max) {
                    return choice;
                }
            } catch (NumberFormatException ignored) {
            }
            System.out.println("Invalid option, try again.");
        }
    }
}
