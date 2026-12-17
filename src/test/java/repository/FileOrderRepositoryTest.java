package repository;

import model.CartItem;
import model.Customer;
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
}
