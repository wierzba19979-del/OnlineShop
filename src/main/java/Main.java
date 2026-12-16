import model.Computer;
import model.Electronics;
import model.Smartphone;
import repository.*;
import service.*;
import cli.ShopConsoleCLI;

import java.math.BigDecimal;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        ProductManager productManager = new ProductManager(List.of(
                new ComputerService(new ComputerRepository()),
                new SmartphoneService(new SmartphoneRepository()),
                new ElectronicsService(new ElectronicsRepository())
        ));
        InvoiceGenerator invoiceGenerator = new InvoiceGenerator();
        OrderRepository orderRepository = new FileOrderRepository("orders.txt");
        OrderProcessor orderProcessor = new OrderProcessor(invoiceGenerator, orderRepository, productManager);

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

        ShopConsoleCLI consoleUI = new ShopConsoleCLI(productManager, orderProcessor);
        consoleUI.start();
    }
}
