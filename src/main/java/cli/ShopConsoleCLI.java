package cli;

import discount.DiscountService;
import exception.*;
import lombok.RequiredArgsConstructor;
import model.*;
import service.InvoiceGenerator;
import service.OrderProcessor;
import service.ProductManager;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.CompletionException;

/**
 * Console user interface of the shop: browse products, fill the cart and place an order.
 * <p>
 * Business errors ({@link exception.ShopException}) and bad input are caught in {@link #start()} and printed;
 * the loop goes on. Order processing runs asynchronously, but the UI waits for the result.
 */
@RequiredArgsConstructor
public class ShopConsoleCLI {
    private final ProductManager productManager;
    private final OrderProcessor orderProcessor;
    private final InvoiceGenerator invoiceGenerator;
    private final Scanner scanner;
    private final ProductConfigurator productConfigurator;
    private final Cart cart = new Cart();
    private final DiscountService discountService;

    /** Runs the main menu until the user chooses exit or the input is closed. */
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
                        case "3" -> printCart();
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
                } catch (NoSuchElementException e) {
                    throw e;
                } catch (ShopException e) {
                    System.out.println("Shop error: " + e.getMessage());
                } catch (NumberFormatException e) {
                    System.out.println("Input error: please enter a valid number.");
                } catch (IllegalArgumentException e) {
                    System.out.println("Invalid input: " + e.getMessage());
                } catch (Exception e) {
                    System.out.println("Unexpected error (" + e.getClass().getSimpleName() + "): " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed, exiting.");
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
        cart.ensureAvailable(product, quantity);
        ProductConfiguration configuration = productConfigurator.configure(product);
        cart.addProduct(product, quantity, configuration);
        System.out.println("Product added to cart!");
        System.out.println("Unit price: " + product.getPrice().add(configuration.extraPrice()) + " PLN");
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
        Customer customer = readCustomer();
        List<Discount> discounts = discountService.evaluate(cart.getItems());
        Order order = cart.placeOrder(orderProcessor.nextOrderId(), customer, discounts);
        try {
            orderProcessor.processAsync(order).join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw e;
        }
        cart.clear();
        System.out.println("Order #" + order.getId() + " processed successfully.");
        System.out.println(invoiceGenerator.generate(order));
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

    private Customer readCustomer() {
        System.out.println("=== Customer Details ===");
        while (true) {
            System.out.print("Full name: ");
            String fullName = scanner.nextLine();
            System.out.print("Email: ");
            String email = scanner.nextLine();
            System.out.print("Shipping address: ");
            String address = scanner.nextLine();
            try {
                return new Customer(fullName, email, address);
            } catch (InvalidCustomerDataException e) {
                System.out.println(e.getMessage() + " Please try again.");
            }
        }
    }

    private void printCart() {
        if (cart.getItems().isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }
        System.out.println("=== Shopping Cart ===");
        cart.getItems().forEach(item -> System.out.printf(
                "- %s | %d x %s PLN = %s PLN%n",
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTotalPrice()
        ));
        List<Discount> discounts = discountService.evaluate(cart.getItems());
        BigDecimal discountsTotal = discounts.stream()
                .map(Discount::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!discounts.isEmpty()) {
            System.out.println("Subtotal: " + cart.calculateTotal() + " PLN");
            discounts.forEach(d -> System.out.println("Discount: " + d.description() + " -" + d.amount() + " PLN"));
        }
        System.out.println("Total: " + cart.calculateTotal().subtract(discountsTotal) + " PLN\n");
    }
}
