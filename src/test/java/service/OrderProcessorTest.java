package service;

import exception.DataPersistenceException;
import exception.OrderProcessingException;
import exception.OutOfStockException;
import model.CartItem;
import model.Computer;
import model.Customer;
import model.Electronics;
import model.Order;
import model.OrderStatus;
import model.Product;
import model.ProductConfiguration;
import model.Smartphone;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.ComputerRepository;
import repository.ElectronicsRepository;
import repository.OrderRepository;
import repository.SmartphoneRepository;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class OrderProcessorTest {

    private static final Customer CUSTOMER = new Customer("Jan Kowalski", "jan@example.com", "ul. Testowa 1");

    @Mock
    private OrderRepository repository;

    private ProductManager productManager;
    private OrderProcessor processor;
    private Computer computer;
    private Smartphone smartphone;

    @BeforeEach
    void setUp() {
        productManager = new ProductManager(List.of(
                new ComputerService(new ComputerRepository()),
                new SmartphoneService(new SmartphoneRepository()),
                new ElectronicsService(new ElectronicsRepository())));
        processor = new OrderProcessor(repository, productManager);
        computer = Computer.builder().name("PC").price(new BigDecimal("1000.00")).availableQuantity(5).build();
        smartphone = Smartphone.builder().name("Phone").price(new BigDecimal("2000.00")).availableQuantity(3).build();
        productManager.addProduct(computer);
        productManager.addProduct(smartphone);
    }

    private static CartItem item(Product product, int quantity) {
        return new CartItem(product, quantity, ProductConfiguration.none(), product.getPrice());
    }

    private static Order order(long id, CartItem... items) {
        BigDecimal total = Arrays.stream(items)
                .map(CartItem::getTotalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Order(id, CUSTOMER, List.of(items), total);
    }

    private static DataPersistenceException diskFull(long orderId) {
        return new DataPersistenceException(orderId, new RuntimeException("disk full"));
    }

    @Test
    void successfulOrderReservesStockSavesAndMarksProcessed() {
        Order order = order(1, item(computer, 2), item(smartphone, 1));

        processor.processOrder(order);

        assertEquals(3, computer.getAvailableQuantity());
        assertEquals(2, smartphone.getAvailableQuantity());
        assertEquals(OrderStatus.PROCESSED, order.getStatus());
        assertEquals(List.of(order), processor.getProcessedOrders());
        verify(repository).save(order);
    }

    @Test
    void theSameOrderInstanceIsPassedToTheRepository() {
        Order order = order(1, item(computer, 1));
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);

        processor.processOrder(order);

        verify(repository).save(captor.capture());
        assertSame(order, captor.getValue());
    }

    @Test
    void nullOrderIsRejectedAndNothingIsSaved() {
        assertThrows(OrderProcessingException.class, () -> processor.processOrder(null));

        verifyNoInteractions(repository);
    }

    @Test
    void alreadyProcessedOrderIsRejectedAndStockIsNotReservedTwice() {
        Order order = order(1, item(computer, 2));
        processor.processOrder(order);

        OrderProcessingException exception =
                assertThrows(OrderProcessingException.class, () -> processor.processOrder(order));

        assertTrue(exception.getMessage().contains("#1"));
        assertEquals(3, computer.getAvailableQuantity());
        verify(repository, times(1)).save(order);
    }

    @Test
    void notEnoughStockLeavesEverythingUntouchedAndNothingIsSaved() {
        Order order = order(1, item(computer, 6));

        assertThrows(OutOfStockException.class, () -> processor.processOrder(order));

        assertEquals(5, computer.getAvailableQuantity());
        assertEquals(OrderStatus.NEW, order.getStatus());
        assertTrue(processor.getProcessedOrders().isEmpty());
        verify(repository, never()).save(any(Order.class));
    }

    @Test
    void whenLaterItemIsOutOfStockEarlierReservationsAreReleased() {
        Order order = order(1, item(computer, 2), item(smartphone, 4));

        assertThrows(OutOfStockException.class, () -> processor.processOrder(order));

        assertEquals(5, computer.getAvailableQuantity());
        assertEquals(3, smartphone.getAvailableQuantity());
        verify(repository, never()).save(any(Order.class));
    }

    @Test
    void failedSaveRestoresStockAndStatusAndPropagatesTheError() {
        Order order = order(1, item(computer, 2), item(smartphone, 1));
        doThrow(diskFull(1L)).when(repository).save(any(Order.class));

        assertThrows(DataPersistenceException.class, () -> processor.processOrder(order));

        assertEquals(5, computer.getAvailableQuantity());
        assertEquals(3, smartphone.getAvailableQuantity());
        assertEquals(OrderStatus.NEW, order.getStatus());
        assertTrue(processor.getProcessedOrders().isEmpty());
    }

    @Test
    void orderThatFailedToSaveCanBeProcessedAgainAfterTheProblemIsFixed() {
        Order order = order(1, item(computer, 2));
        doThrow(diskFull(1L)).doNothing().when(repository).save(order);

        assertThrows(DataPersistenceException.class, () -> processor.processOrder(order));
        processor.processOrder(order);

        assertEquals(3, computer.getAvailableQuantity());
        assertEquals(OrderStatus.PROCESSED, order.getStatus());
        verify(repository, times(2)).save(order);
    }

    @Test
    void sameProductInTwoItemsIsReservedAsOneSum() {
        Order order = order(1, item(computer, 3), item(computer, 3));

        assertThrows(OutOfStockException.class, () -> processor.processOrder(order));

        assertEquals(5, computer.getAvailableQuantity());
        verify(repository, never()).save(any(Order.class));
    }

    @Test
    void processedOrdersListCannotBeModifiedFromOutside() {
        assertThrows(UnsupportedOperationException.class, () -> processor.getProcessedOrders().add(null));
    }

    @Test
    void parallelOrdersNeverSellMoreThanInStock() throws InterruptedException {
        Electronics headphones = Electronics.builder().name("Headphones")
                .price(new BigDecimal("300.00")).availableQuantity(10).build();
        productManager.addProduct(headphones);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 1; i <= 20; i++) {
            long id = i;
            pool.submit(() -> {
                try {
                    processor.processOrder(order(id, item(headphones, 1)));
                    succeeded.incrementAndGet();
                } catch (OutOfStockException e) {
                    rejected.incrementAndGet();
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(10, succeeded.get());
        assertEquals(10, rejected.get());
        assertEquals(0, headphones.getAvailableQuantity());
        verify(repository, times(10)).save(any(Order.class));
    }
}
