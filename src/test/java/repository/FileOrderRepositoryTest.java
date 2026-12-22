package repository;

import model.CartItem;
import model.Customer;
import model.Discount;
import model.Electronics;
import model.Order;
import model.ProductConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileOrderRepositoryTest {

    private static Order order(long id, String customerName) {
        Electronics headphones = Electronics.builder().id(3L).name("Sony WH-1000XM5")
                .price(new BigDecimal("1299.00")).availableQuantity(5).build();
        return new Order(id, new Customer(customerName, "jan@example.com", "ul. Testowa 1"),
                List.of(new CartItem(headphones, 1, ProductConfiguration.none(), new BigDecimal("1299.00"))),
                new BigDecimal("1299.00"));
    }

    private static Path newTempFile() throws IOException {
        Path file = Files.createTempFile("orders", ".txt");
        Files.delete(file);                                           // the repository must cope with a missing file
        return file;
    }

    @Test
    void orderNumbersContinueAfterRestart() throws IOException {
        Path file = newTempFile();
        try {
            FileOrderRepository first = new FileOrderRepository(file.toString());
            assertEquals(1L, first.nextOrderId());
            first.save(order(1L, "Jan"));
            assertEquals(2L, first.nextOrderId());
            first.save(order(2L, "Anna"));

            FileOrderRepository afterRestart = new FileOrderRepository(file.toString());
            assertEquals(3L, afterRestart.nextOrderId());
            assertEquals(2, afterRestart.findAllRawRecords().size());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void userInputCannotBreakTheRecordFormat() throws IOException {
        Path file = newTempFile();
        try {
            FileOrderRepository repository = new FileOrderRepository(file.toString());
            repository.save(order(1L, "Evil | Name\nOrder #99 | fake"));

            assertEquals(1, repository.findAllRawRecords().size());
            assertEquals(2L, new FileOrderRepository(file.toString()).nextOrderId());   // not 100
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void missingFileMeansNoOrdersAndNumberingStartsAtOne() throws IOException {
        Path file = newTempFile();
        FileOrderRepository repository = new FileOrderRepository(file.toString());
        assertTrue(repository.findAllRawRecords().isEmpty());
        assertEquals(1L, repository.nextOrderId());
    }

    @Test
    void parallelCallsNeverReturnTheSameOrderId() throws Exception {
        Path file = newTempFile();
        FileOrderRepository repository = new FileOrderRepository(file.toString());
        java.util.Set<Long> ids = java.util.concurrent.ConcurrentHashMap.newKeySet();
        List<Thread> threads = new java.util.ArrayList<>();
        for (int t = 0; t < 8; t++) {
            Thread thread = new Thread(() -> {
                for (int i = 0; i < 1000; i++) {
                    ids.add(repository.nextOrderId());
                }
            });
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
        assertEquals(8000, ids.size());
    }

    @Test
    void orderIdMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> order(0L, "Jan"));
    }

    @Test
    void recordHasCleanProductNameOnceAndListsDiscounts() throws IOException {
        Path file = newTempFile();
        try {
            Electronics product = Electronics.builder().id(1L).name("Cable | 2m\nUSB")
                    .price(new BigDecimal("100.00")).availableQuantity(5).build();
            Order order = new Order(1L, new Customer("Jan", "jan@example.com", "ul. Testowa 1"),
                    List.of(new CartItem(product, 1, ProductConfiguration.none(), new BigDecimal("100.00"))),
                    List.of(new Discount("Promotion 10%", new BigDecimal("10.00"))),
                    new BigDecimal("90.00"));
            FileOrderRepository repository = new FileOrderRepository(file.toString());
            repository.save(order);

            List<String> records = repository.findAllRawRecords();
            assertEquals(1, records.size());
            assertTrue(records.get(0).contains("Items: [Cable / 2m USB | Quantity: 1 |"), records.get(0));
            assertTrue(records.get(0).contains("| Discounts: [Promotion 10%: -10.00 PLN] | Total: 90.00 PLN"), records.get(0));
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
