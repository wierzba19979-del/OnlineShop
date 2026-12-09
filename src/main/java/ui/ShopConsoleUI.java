package ui;

import exception.*;
import lombok.RequiredArgsConstructor;
import model.Cart;
import model.Customer;
import model.Order;
import model.Product;
import service.OrderProcessor;
import service.ProductManager;

import java.util.List;
import java.util.Scanner;

@RequiredArgsConstructor
public class ShopConsoleUI {
    private final ProductManager productManager;
    private final OrderProcessor orderProcessor;
    private final Cart cart = new Cart();
    private final Scanner scanner = new Scanner(System.in);
    private long nextOrderId = 1L;

    public void start() {
        boolean running = true;
        System.out.println("Welcome to the Online Electronics Shop!");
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
                    default -> System.out.println("Invalid option. Please choose 0-5.");
                }
            } catch (ProductNotFoundException | OutOfStockException | OrderProcessingException
                     | InvalidQuantityException | DuplicateProductException e) {
                System.out.println("Shop error: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Input error: Please enter a valid number.");
            } catch (Exception e) {
                System.out.println("Unexpected error: " + e.getMessage());
            }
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
        List<Product> products = productManager.getAllProducts();
        if (products.isEmpty()) {
            System.out.println("No products available in the shop.");
            return;
        }
        System.out.println("=== Available Products ===");
        products.forEach(System.out::println);
    }

    private void handleAddToCart() {
        printProducts();
        System.out.print("Enter product ID: ");
        long productId = Long.parseLong(scanner.nextLine().trim());
        Product product = productManager.getProductById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        System.out.print("Enter quantity: ");
        int quantity = Integer.parseInt(scanner.nextLine().trim());
        cart.addProduct(product, quantity);
        System.out.println("Product added to cart!");
    }

    private void handleRemoveFromCart() {
        cart.viewCart();
        if (cart.getItems().isEmpty()) {
            return;
        }
        System.out.print("Enter product ID to remove: ");
        long productId = Long.parseLong(scanner.nextLine().trim());
        if (cart.removeProduct(productId)) {
            System.out.println("Product removed from cart.");
        } else {
            System.out.println("Product not found in cart.");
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
        Order order = cart.placeOrder(nextOrderId++, customer);
        orderProcessor.processOrder(order);
    }
}
