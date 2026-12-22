package service;

import exception.OutOfStockException;
import exception.ProductNotFoundException;
import model.CartItem;
import model.Computer;
import model.Electronics;
import model.Product;
import model.ProductConfiguration;
import model.Smartphone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import repository.ComputerRepository;
import repository.ElectronicsRepository;
import repository.SmartphoneRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ProductManagerTest {

    private ProductManager manager;

    @BeforeEach
    void setUp() {
        manager = new ProductManager(List.of(
                new ComputerService(new ComputerRepository()),
                new SmartphoneService(new SmartphoneRepository()),
                new ElectronicsService(new ElectronicsRepository())
        ));
    }

    private Computer computer(String name, int quantity) {
        return Computer.builder().name(name).price(new BigDecimal("1000.00")).availableQuantity(quantity).build();
    }

    private Smartphone smartphone(String name, int quantity) {
        return Smartphone.builder().name(name).price(new BigDecimal("2000.00")).availableQuantity(quantity).build();
    }

    // --- ids per type ---

    private static CartItem item(Product product, int quantity) {
        return new CartItem(product, quantity, ProductConfiguration.none(), product.getPrice());
    }

    @Test
    void idsStartAtOneSeparatelyForEachType() {
        Computer c1 = computer("PC 1", 1);
        Computer c2 = computer("PC 2", 1);
        Smartphone s1 = smartphone("Phone 1", 1);
        Electronics e1 = Electronics.builder().name("Headphones")
                .price(new BigDecimal("300.00")).availableQuantity(1).build();

        manager.addProduct(c1);
        manager.addProduct(c2);
        manager.addProduct(s1);
        manager.addProduct(e1);

        assertEquals(1L, c1.getId());
        assertEquals(2L, c2.getId());
        assertEquals(1L, s1.getId());
        assertEquals(1L, e1.getId());
    }

    @Test
    void sameIdInDifferentTypesAreDifferentProducts() {
        Computer c = computer("PC", 1);
        Smartphone s = smartphone("Phone", 1);
        manager.addProduct(c);
        manager.addProduct(s);

        assertFalse(c.isSameProductAs(s));
        assertSame(c, manager.getProduct(Computer.class, 1).orElseThrow());
        assertSame(s, manager.getProduct(Smartphone.class, 1).orElseThrow());
    }

    @Test
    void getProductDoesNotFindIdFromAnotherType() {
        manager.addProduct(computer("PC", 1));

        Optional<Smartphone> found = manager.getProduct(Smartphone.class, 1);

        assertTrue(found.isEmpty());
    }

    @Test
    void addProductRejectsProductThatAlreadyHasId() {
        Computer c = Computer.builder().id(7L).name("PC")
                .price(new BigDecimal("1000.00")).availableQuantity(1).build();

        assertThrows(IllegalArgumentException.class, () -> manager.addProduct(c));
    }

    @Test
    void addingTheSameObjectTwiceIsRejected() {
        Computer c = computer("PC", 1);
        manager.addProduct(c);

        assertThrows(IllegalArgumentException.class, () -> manager.addProduct(c));
        assertEquals(1, manager.getProducts(Computer.class).size());
    }

    // --- validation ---

    @Test
    void addProductRejectsInvalidData() {
        assertThrows(IllegalArgumentException.class, () -> manager.addProduct(null));
        assertThrows(IllegalArgumentException.class, () -> manager.addProduct(computer(" ", 1)));
        assertThrows(IllegalArgumentException.class, () -> manager.addProduct(computer("PC", -1)));
        assertThrows(IllegalArgumentException.class, () -> manager.addProduct(
                Computer.builder().name("PC").price(BigDecimal.ZERO).availableQuantity(1).build()));
        assertThrows(IllegalArgumentException.class, () -> manager.addProduct(
                Computer.builder().name("PC").price(null).availableQuantity(1).build()));
        assertTrue(manager.getAllProducts().isEmpty());
    }

    @Test
    void addProductRejectsTypeWithoutService() {
        ProductManager onlyComputers = new ProductManager(List.of(new ComputerService(new ComputerRepository())));

        assertThrows(IllegalArgumentException.class, () -> onlyComputers.addProduct(smartphone("Phone", 1)));
    }

    @Test
    void constructorRejectsEmptyAndDuplicatedServices() {
        assertThrows(IllegalArgumentException.class, () -> new ProductManager(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ProductManager(List.of(
                new ComputerService(new ComputerRepository()),
                new ComputerService(new ComputerRepository()))));
    }

    // --- remove / update ---

    @Test
    void removeProductAffectsOnlyGivenType() {
        manager.addProduct(computer("PC", 1));
        manager.addProduct(smartphone("Phone", 1));

        manager.removeProduct(Computer.class, 1);

        assertTrue(manager.getProduct(Computer.class, 1).isEmpty());
        assertTrue(manager.getProduct(Smartphone.class, 1).isPresent());
    }

    @Test
    void removeMissingProductThrows() {
        assertThrows(ProductNotFoundException.class, () -> manager.removeProduct(Computer.class, 99));
    }

    @Test
    void updateProductChangesFieldsAndValidates() {
        Computer c = computer("PC", 5);
        manager.addProduct(c);

        manager.updateProduct(Computer.class, 1, "PC v2", new BigDecimal("1500.00"), 8);

        assertEquals("PC v2", c.getName());
        assertEquals(new BigDecimal("1500.00"), c.getPrice());
        assertEquals(8, c.getAvailableQuantity());
        assertThrows(IllegalArgumentException.class,
                () -> manager.updateProduct(Computer.class, 1, "PC", BigDecimal.ZERO, 8));
        assertThrows(IllegalArgumentException.class,
                () -> manager.updateProduct(Computer.class, 1, "PC", new BigDecimal("10"), -1));
        assertThrows(ProductNotFoundException.class,
                () -> manager.updateProduct(Computer.class, 99, "PC", new BigDecimal("10"), 1));
        assertEquals("PC v2", c.getName());
    }

    // --- stock reservation ---

    @Test
    void reserveSumsQuantitiesOfTheSameProduct() {
        Computer c = computer("PC", 5);
        manager.addProduct(c);

        manager.reserveOrderStock(List.of(item(c, 2), item(c, 3)));

        assertEquals(0, c.getAvailableQuantity());
    }

    @Test
    void reserveDoesNotMixProductsWithTheSameIdFromDifferentTypes() {
        Computer c = computer("PC", 5);
        Smartphone s = smartphone("Phone", 5);
        manager.addProduct(c);
        manager.addProduct(s);

        manager.reserveOrderStock(List.of(item(c, 2), item(s, 1)));

        assertEquals(3, c.getAvailableQuantity());
        assertEquals(4, s.getAvailableQuantity());
    }

    @Test
    void failedReservationRollsBackEverything() {
        Computer c = computer("PC", 5);
        Smartphone s = smartphone("Phone", 2);
        manager.addProduct(c);
        manager.addProduct(s);

        assertThrows(OutOfStockException.class,
                () -> manager.reserveOrderStock(List.of(item(c, 3), item(s, 3))));

        assertEquals(5, c.getAvailableQuantity());
        assertEquals(2, s.getAvailableQuantity());
    }

    @Test
    void releaseRestoresStock() {
        Computer c = computer("PC", 5);
        manager.addProduct(c);
        List<CartItem> items = List.of(item(c, 4));
        manager.reserveOrderStock(items);

        manager.releaseOrderStock(items);

        assertEquals(5, c.getAvailableQuantity());
    }

    @Test
    void reserveRejectsEmptyOrInvalidItems() {
        Computer c = computer("PC", 5);
        manager.addProduct(c);

        assertThrows(IllegalArgumentException.class, () -> manager.reserveOrderStock(List.of()));
        assertThrows(IllegalArgumentException.class, () -> manager.reserveOrderStock(null));
        assertThrows(IllegalArgumentException.class,
                () -> manager.reserveOrderStock(List.of(item(c, 0))));
        assertEquals(5, c.getAvailableQuantity());
    }

    @Test
    void reservingProductThatWasNotRegisteredFails() {
        Computer unknown = Computer.builder().id(42L).name("Ghost")
                .price(new BigDecimal("1.00")).availableQuantity(1).build();

        assertThrows(ProductNotFoundException.class,
                () -> manager.reserveOrderStock(List.of(item(unknown, 1))));
    }

    // --- concurrency ---

    @Test
    void concurrentReservationsNeverSellMoreThanInStock() throws InterruptedException {
        int stock = 10;
        int threads = 40;
        Computer c = computer("PC", stock);
        manager.addProduct(c);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    manager.reserveOrderStock(List.of(item(c, 1)));
                    succeeded.incrementAndGet();
                } catch (OutOfStockException e) {
                    rejected.incrementAndGet();
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(stock, succeeded.get());
        assertEquals(threads - stock, rejected.get());
        assertEquals(0, c.getAvailableQuantity());
    }

    @Test
    void concurrentAddsGiveUniqueIdsWithinEachType() throws InterruptedException {
        int count = 200;
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < count; i++) {
            int n = i;
            pool.submit(() -> manager.addProduct(computer("PC " + n, 1)));
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        List<Computer> all = manager.getProducts(Computer.class);
        assertEquals(count, all.size());
        assertEquals(count, all.stream().map(Product::getId).distinct().count());
        assertEquals(count, all.get(all.size() - 1).getId());
    }
}
