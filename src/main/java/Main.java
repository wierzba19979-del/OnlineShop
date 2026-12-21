import cli.ProductConfigurator;
import discount.CategoryPromotionPolicy;
import discount.DiscountService;
import discount.OrderValueDiscountPolicy;
import discount.QuantityDiscountPolicy;
import model.Computer;
import model.Electronics;
import model.Smartphone;
import repository.*;
import service.*;
import cli.ShopConsoleCLI;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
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
}
