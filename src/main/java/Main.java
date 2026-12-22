import cli.ProductConfigurator;
import discount.CategoryPromotionPolicy;
import discount.DiscountService;
import discount.OrderValueDiscountPolicy;
import discount.QuantityDiscountPolicy;
import model.Cart;
import model.Computer;
import model.Customer;
import model.Electronics;
import model.Order;
import model.ProductConfiguration;
import model.Smartphone;
import repository.*;
import service.*;
import cli.ShopConsoleCLI;
import exception.ShopException;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
        try {
            if (args.length > 0 && args[0].equals("demo")) {
                runConcurrentOrdersDemo();
            } else {
                runShop();
            }
        } catch (ShopException e) {
            System.err.println("Cannot start the shop: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void runShop() {
        ProductManager productManager = new ProductManager(List.of(
                new ComputerService(new ComputerRepository()),
                new SmartphoneService(new SmartphoneRepository()),
                new ElectronicsService(new ElectronicsRepository())
        ));
        InvoiceGenerator invoiceGenerator = new InvoiceGenerator(ZoneId.of("Europe/Warsaw"));
        OrderRepository orderRepository = new FileOrderRepository("orders.txt");

        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            OrderProcessor orderProcessor = new OrderProcessor(orderRepository, productManager, executor);

            productManager.addProduct(Computer.builder()
                    .name("Dell XPS 15")
                    .price(new BigDecimal("4500.00"))
                    .availableQuantity(5)
                    .build());

            productManager.addProduct(Computer.builder()
                    .name("Lenovo ThinkPad")
                    .price(new BigDecimal("4255.00"))
                    .availableQuantity(3)
                    .build());

            productManager.addProduct(Smartphone.builder()
                    .name("Samsung Galaxy S24")
                    .price(new BigDecimal("3000.00"))
                    .availableQuantity(10)
                    .build());

            productManager.addProduct(Electronics.builder()
                    .name("Sony WH-1000XM5")
                    .price(new BigDecimal("1299.00"))
                    .availableQuantity(15)
                    .build());
            Scanner scanner = new Scanner(System.in);
            ConfigOptionManager optionManager = new ConfigOptionManager(
                    new YamlConfigOptionRepository(Path.of("options.yml"), "/options.yml"));
            ProductConfigurator productConfigurator = new ProductConfigurator(scanner, optionManager);
            DiscountService discountService = new DiscountService(List.of(
                    new QuantityDiscountPolicy(3, 10),
                    new OrderValueDiscountPolicy(new BigDecimal("5000"), 5),
                    new CategoryPromotionPolicy(Electronics.class, 10)), 30);
            ShopConsoleCLI consoleUI = new ShopConsoleCLI(
                    productManager, orderProcessor, invoiceGenerator, scanner, productConfigurator, discountService);
            consoleUI.start();
        } finally {
            executor.shutdown();
        }
    }

    /** Shows concurrent processing: 6 orders for 2 pieces each compete for 8 pieces in stock. */
    private static void runConcurrentOrdersDemo() {
        ProductManager productManager = new ProductManager(List.of(
                new ElectronicsService(new ElectronicsRepository())));
        Electronics headphones = Electronics.builder()
                .name("Sony WH-1000XM5")
                .price(new BigDecimal("1299.00"))
                .availableQuantity(8)
                .build();
        productManager.addProduct(headphones);

        OrderRepository repository = new FileOrderRepository("demo-orders.txt") {
            @Override
            public void save(Order order) {
                System.out.println("Saving order #" + order.getId() + " on " + Thread.currentThread().getName());
                super.save(order);
            }
        };

        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            OrderProcessor orderProcessor = new OrderProcessor(repository, productManager, executor);
            List<Order> orders = new ArrayList<>();
            for (int i = 1; i <= 6; i++) {
                Cart cart = new Cart();
                cart.addProduct(headphones, 2, ProductConfiguration.none());
                orders.add(cart.placeOrder(orderProcessor.nextOrderId(),
                        new Customer("Customer " + i, "customer" + i + "@example.com", "Warsaw")));
            }

            System.out.println("Stock before: " + headphones.getAvailableQuantity());
            orderProcessor.processAll(orders).forEach(result -> System.out.println(
                    "Order #" + result.order().getId() + ": "
                            + (result.isSuccess() ? "OK" : "REJECTED - " + result.error().getMessage())));
            System.out.println("Stock after: " + headphones.getAvailableQuantity());
        } finally {
            executor.shutdown();
        }
    }
}
