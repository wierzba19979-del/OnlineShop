package cli;

import exception.*;
import lombok.RequiredArgsConstructor;
import model.*;
import service.OrderProcessor;
import service.ProductManager;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class ShopConsoleCLI {
    private final ProductManager productManager;
    private final OrderProcessor orderProcessor;
    private final Cart cart = new Cart();
    private final Scanner scanner = new Scanner(System.in);

    public void start() {
        boolean running = true;
        System.out.println("Welcome to the Online Electronics Shop!");
        try {
            while (running) {
                printMenu();
                String choice = scanner.nextLine().trim();
                try {
                    switch (choice) {
                        case "1" -> printProducts();
                        case "2" -> handleAddToCart();
                        case "3" -> cart.viewCart();
                        case "4" -> handleRemoveFromCart();
                        case "5" -> handlePlaceOrder();
                        case "0" -> {
                            running = false;
                            System.out.println("Thank you for visiting! Goodbye.");
                        }
                        default -> System.out.println(
                                "Invalid option. Please choose 0-5."
                        );
                    }
                } catch (ProductNotFoundException | OutOfStockException
                         | OrderProcessingException | InvalidQuantityException
                         | DuplicateProductException e) {
                    System.out.println("Shop error: " + e.getMessage());
                } catch (NumberFormatException e) {
                    System.out.println("Input error: Please enter a valid number.");
                } catch (Exception e) {
                    System.out.println("Unexpected error: " + e.getMessage());
                }
            }
        } finally {
            scanner.close();
        }
    }

    private void printMenu() {
        System.out.println("\n=== MAIN MENU ===");
        System.out.println("1. Browse products");
        System.out.println("2. Add product to cart");
        System.out.println("3. View cart");
        System.out.println("4. Remove product from cart");
        System.out.println("5. Place order");
        System.out.println("0. Exit");
        System.out.print("Choose an option: ");
    }

    private void printProducts() {
        System.out.println("=== Available Products ===");
        for (Class<? extends Product> type : productManager.getProductTypes()) {
            printProducts(type);
        }
    }

    private void printProducts(Class<? extends Product> type) {
        System.out.println("=== " + type.getSimpleName() + " ===");
        List<? extends Product> products = productManager.getProducts(type);
        if (products.isEmpty()) {
            System.out.println("(none)");
            return;
        }
        products.forEach(System.out::println);
    }

    private void handleAddToCart() {
        Class<? extends Product> type = chooseCategory();
        printProducts(type);
        System.out.print("Enter product ID: ");
        long productId = Long.parseLong(scanner.nextLine().trim());
        Product product = productManager.getProduct(type, productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        System.out.print("Enter quantity: ");
        int quantity = Integer.parseInt(scanner.nextLine().trim());
        if (quantity <= 0) {
            throw new InvalidQuantityException(quantity);
        }
        Map<String, String> configuration = Map.of();
        BigDecimal unitPrice = product.getPrice();
        if (product instanceof Computer computer) {
            configuration = configureComputer();
            unitPrice = calculateComputerPrice(computer, configuration);
        } else if (product instanceof Smartphone smartphone) {
            configuration = configureSmartphone();
            unitPrice = calculateSmartphonePrice(smartphone, configuration);
        }
        cart.addProduct(product, quantity, configuration, unitPrice);
        System.out.println("Product added to cart!");
        System.out.println("Unit price: " + unitPrice + " PLN");
    }

    private void handleRemoveFromCart() {
        List<CartItem> items = cart.getItems();
        if (items.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }
        System.out.println("=== Cart Items ===");
        for (int i = 0; i < items.size(); i++) {
            CartItem item = items.get(i);
            System.out.printf(
                    "%d. %s | Quantity: %d | Price: %s PLN%n",
                    i + 1,
                    item.getDescription(),
                    item.getQuantity(),
                    item.getTotalPrice()
            );
        }
        System.out.print("Choose item number to remove: ");
        int itemNumber = Integer.parseInt(scanner.nextLine().trim());
        if (cart.removeItem(itemNumber - 1)) {
            System.out.println("Product removed from cart.");
        } else {
            System.out.println("Invalid item number.");
        }
    }

    private void handlePlaceOrder() {
        if (cart.getItems().isEmpty()) {
            System.out.println("Your cart is empty. Add products before placing an order.");
            return;
        }
        System.out.println("=== Customer Details ===");
        System.out.print("Full name: ");
        String fullName = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Shipping address: ");
        String address = scanner.nextLine().trim();
        Customer customer = new Customer(fullName, email, address);
        Order order = cart.placeOrder(orderProcessor.nextOrderId(), customer);
        orderProcessor.processOrder(order);
        cart.clear();
        System.out.println("Thank you for your order!");
    }

    private Class<? extends Product> chooseCategory() {
        List<Class<? extends Product>> types = productManager.getProductTypes();
        for (int i = 0; i < types.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, types.get(i).getSimpleName());
        }
        System.out.print("Choose category: ");
        int choice = Integer.parseInt(scanner.nextLine().trim());
        if (choice < 1 || choice > types.size()) {
            throw new IllegalArgumentException("Invalid category.");
        }
        return types.get(choice - 1);
    }

    private Map<String, String> configureComputer() {
        System.out.println("\n=== Computer Configuration ===");
        Processor[] processors = Processor.values();
        System.out.println("Available processors:");
        for (int i = 0; i < processors.length; i++) {
            Processor processor = processors[i];
            System.out.printf(
                    "%d. %s - %s (+%s PLN)%n",
                    i + 1,
                    processor.name(),
                    processor.getDisplayName(),
                    processor.getPrice()
            );
        }
        System.out.print("Choose processor (1-" + processors.length + "): ");
        int processorChoice = Integer.parseInt(scanner.nextLine().trim());
        if (processorChoice < 1 || processorChoice > processors.length) {
            throw new IllegalArgumentException("Invalid processor choice.");
        }
        Processor processor = processors[processorChoice - 1];
        Ram[] ramOptions = Ram.values();
        System.out.println("\nAvailable RAM:");
        for (int i = 0; i < ramOptions.length; i++) {
            Ram ram = ramOptions[i];
            System.out.printf(
                    "%d. %d GB (+%s PLN)%n",
                    i + 1,
                    ram.getSizeGb(),
                    ram.getPrice()
            );
        }
        System.out.print("Choose RAM (1-" + ramOptions.length + "): ");
        int ramChoice = Integer.parseInt(scanner.nextLine().trim());
        if (ramChoice < 1 || ramChoice > ramOptions.length) {
            throw new IllegalArgumentException("Invalid RAM choice.");
        }
        Ram ram = ramOptions[ramChoice - 1];
        return Map.of("processor", processor.name(), "ram", ram.name());
    }

    private BigDecimal calculateComputerPrice(Computer computer, Map<String, String> configuration) {
        Processor processor = Processor.valueOf(configuration.get("processor"));
        Ram ram = Ram.valueOf(configuration.get("ram"));
        return computer.getPrice().add(processor.getPrice()).add(ram.getPrice());
    }

    private Map<String, String> configureSmartphone() {
        System.out.println("\n=== Smartphone Configuration ===");
        PhoneColor[] colors = PhoneColor.values();
        System.out.println("Available colors:");
        for (int i = 0; i < colors.length; i++) {
            PhoneColor color = colors[i];
            System.out.printf(
                    "%d. %s%n",
                    i + 1,
                    color.getDisplayName()
            );
        }
        System.out.print("Choose color (1-" + colors.length + "): ");
        int colorChoice = Integer.parseInt(scanner.nextLine().trim());
        if (colorChoice < 1 || colorChoice > colors.length) {
            throw new IllegalArgumentException("Invalid color choice.");
        }
        PhoneColor color = colors[colorChoice - 1];
        BatteryCapacity[] batteries = BatteryCapacity.values();
        System.out.println("\nAvailable batteries:");
        for (int i = 0; i < batteries.length; i++) {
            BatteryCapacity battery = batteries[i];
            System.out.printf(
                    "%d. %d mAh (+%s PLN)%n",
                    i + 1,
                    battery.getCapacityMah(),
                    battery.getPrice()
            );
        }
        System.out.print("Choose battery (1-" + batteries.length + "): ");
        int batteryChoice = Integer.parseInt(scanner.nextLine().trim());
        if (batteryChoice < 1 || batteryChoice > batteries.length) {
            throw new IllegalArgumentException("Invalid battery choice.");
        }
        BatteryCapacity battery = batteries[batteryChoice - 1];
        Accessory[] accessoryOptions = Accessory.values();
        System.out.println("\nAvailable accessories:");
        for (int i = 0; i < accessoryOptions.length; i++) {
            Accessory accessory = accessoryOptions[i];
            System.out.printf(
                    "%d. %s (+%s PLN)%n",
                    i + 1,
                    accessory.getDisplayName(),
                    accessory.getPrice()
            );
        }
        System.out.println("Enter accessory numbers separated by commas.");
        System.out.println("Press Enter if you do not want accessories.");
        System.out.print("Accessories: ");
        String accessoriesInput = scanner.nextLine().trim();
        EnumSet<Accessory> accessories = EnumSet.noneOf(Accessory.class);
        if (!accessoriesInput.isEmpty()) {
            String[] choices = accessoriesInput.split(",");
            for (String choice : choices) {
                int accessoryChoice = Integer.parseInt(choice.trim());
                if (accessoryChoice < 1 || accessoryChoice > accessoryOptions.length) {
                    throw new IllegalArgumentException(
                            "Invalid accessory choice: " + accessoryChoice
                    );
                }
                accessories.add(accessoryOptions[accessoryChoice - 1]);
            }
        }
        String accessoriesValue = accessories.stream()
                .map(Enum::name)
                .collect(Collectors.joining(","));
        return Map.of("color", color.name(), "battery", battery.name(), "accessories", accessoriesValue);
    }

    private BigDecimal calculateSmartphonePrice(Smartphone smartphone, Map<String, String> configuration) {
        BatteryCapacity battery = BatteryCapacity.valueOf(configuration.get("battery"));
        BigDecimal totalPrice = smartphone.getPrice().add(battery.getPrice());
        String accessoriesValue = configuration.get("accessories");
        if (accessoriesValue != null && !accessoriesValue.isBlank()) {
            for (String accessoryName : accessoriesValue.split(",")) {
                Accessory accessory = Accessory.valueOf(accessoryName);
                totalPrice = totalPrice.add(accessory.getPrice());
            }
        }
        return totalPrice;
    }
}
