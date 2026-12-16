import model.Computer;
import model.Electronics;
import model.Smartphone;
import repository.*;
import service.InvoiceGenerator;
import service.OrderProcessor;
import service.ProductManager;
import cli.ShopConsoleCLI;

import java.math.BigDecimal;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        ComputerRepository computerRepository = new ComputerRepository();
        SmartphoneRepository smartphoneRepository = new SmartphoneRepository();
        ElectronicsRepository electronicsRepository = new ElectronicsRepository();
        ProductManager productManager = new ProductManager(List.of(
                computerRepository,
                smartphoneRepository,
                electronicsRepository
        ));
        InvoiceGenerator invoiceGenerator = new InvoiceGenerator();
        OrderRepository orderRepository = new FileOrderRepository("orders.txt");
        OrderProcessor orderProcessor = new OrderProcessor(invoiceGenerator, orderRepository, productManager);

        productManager.addProduct(Computer.builder()
                .id(1L)
                .name("Dell XPS 15")
                .price(new BigDecimal("4500.00"))
                .availableQuantity(5)
                .build());

        productManager.addProduct(Smartphone.builder()
                .id(2L)
                .name("Samsung Galaxy S24")
                .price(new BigDecimal("3000.00"))
                .availableQuantity(10)
                .build());

        productManager.addProduct(Electronics.builder()
                .id(3L)
                .name("Sony WH-1000XM5")
                .price(new BigDecimal("1299.00"))
                .availableQuantity(15)
                .build());

        ShopConsoleCLI consoleUI = new ShopConsoleCLI(productManager, orderProcessor);
        consoleUI.start();
    }
}
