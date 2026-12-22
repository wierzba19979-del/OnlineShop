package cli;

import discount.DiscountService;
import model.Computer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import repository.ComputerRepository;
import repository.ElectronicsRepository;
import repository.OrderRepository;
import repository.SmartphoneRepository;
import repository.YamlConfigOptionRepository;
import service.ComputerService;
import service.ConfigOptionManager;
import service.ElectronicsService;
import service.InvoiceGenerator;
import service.OrderProcessor;
import service.ProductManager;
import service.SmartphoneService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class ShopConsoleCLITest {

    private final PrintStream originalOut = System.out;
    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();
    private ProductManager productManager;
    private ConfigOptionManager optionManager;

    @BeforeEach
    void setUp() throws IOException {
        System.setOut(new PrintStream(captured, true));
        productManager = new ProductManager(List.of(
                new ComputerService(new ComputerRepository()),
                new SmartphoneService(new SmartphoneRepository()),
                new ElectronicsService(new ElectronicsRepository())));
        productManager.addProduct(Computer.builder().name("PC")
                .price(new BigDecimal("1000.00")).availableQuantity(2).build());
        optionManager = new ConfigOptionManager(new YamlConfigOptionRepository(
                Files.createTempDirectory("cli-test").resolve("options.yml"), "/options.yml"));
    }

    @AfterEach
    void restoreOutput() {
        System.setOut(originalOut);
    }

    private String run(String input) {
        Scanner scanner = new Scanner(input);
        OrderRepository noOrders = new OrderRepository() {
            @Override public void save(model.Order order) { }
            @Override public List<String> findAllRawRecords() { return List.of(); }
            @Override public long nextOrderId() { return 1; }
        };
        ShopConsoleCLI cli = new ShopConsoleCLI(productManager,
                new OrderProcessor(noOrders, productManager, Runnable::run),
                new InvoiceGenerator(), scanner, new ProductConfigurator(scanner, optionManager),
                new DiscountService(List.of(), 30));
        cli.start();
        return captured.toString();
    }

    @Test
    void closedInputEndsTheProgramWithoutException() {
        String output = assertDoesNotThrowAndGet("");

        assertTrue(output.contains("Input closed, exiting."), output);
    }

    @Test
    void inputClosedInTheMiddleOfADialogEndsTheProgramToo() {
        String output = assertDoesNotThrowAndGet("2\n1\n");

        assertTrue(output.contains("Input closed, exiting."), output);
        assertFalse(output.contains("Unexpected error"), output);
    }

    @Test
    void unknownMenuOptionIsReportedAndMenuContinues() {
        String output = run("9\n0\n");

        assertTrue(output.contains("Invalid option"), output);
        assertTrue(output.contains("Goodbye"), output);
    }

    @Test
    void letterInsteadOfNumberIsReportedAsInputError() {
        String output = run("2\nabc\n0\n");

        assertTrue(output.contains("Input error"), output);
        assertTrue(output.contains("Goodbye"), output);
    }

    @Test
    void validationErrorIsReportedAsInvalidInputNotUnexpected() {
        String output = run("2\n7\n0\n");                    // category 7 does not exist

        assertTrue(output.contains("Invalid input"), output);
        assertFalse(output.contains("Unexpected error"), output);
    }

    @Test
    void shopErrorIsReportedWithItsMessage() {
        String output = run("2\n1\n99\n0\n");                // computer, id 99 does not exist

        assertTrue(output.contains("Shop error"), output);
        assertTrue(output.contains("Goodbye"), output);
    }

    @Test
    void outOfStockIsReportedBeforeAnyConfigurationQuestion() {
        String output = run("2\n1\n1\n5\n0\n");              // computer 1, quantity 5 > stock 2

        assertTrue(output.contains("Shop error"), output);
        assertFalse(output.contains("Configuring"), output);
        assertTrue(output.contains("Goodbye"), output);
    }

    private String assertDoesNotThrowAndGet(String input) {
        try {
            return run(input);
        } catch (RuntimeException e) {
            fail("start() must not throw, but threw " + e);
            return "";
        }
    }
}
