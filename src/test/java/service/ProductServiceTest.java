package service;

import exception.OutOfStockException;
import exception.ProductNotFoundException;
import model.Computer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** The service is tested against a mocked repository: only the rules of the service are under test here. */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository<Computer> repository;

    private ProductService<Computer> service;

    @BeforeEach
    void setUp() {
        service = new ComputerService(repository);
    }

    private static Computer computer(String name, String price, int quantity) {
        return Computer.builder().name(name).price(new BigDecimal(price)).availableQuantity(quantity).build();
    }

    // ===== adding =====

    @Test
    void addProductAssignsTheNextIdFromTheRepositoryAndSavesIt() {
        Computer product = computer("PC", "1000.00", 5);
        when(repository.nextId()).thenReturn(7L);

        service.addProduct(product);

        assertEquals(7L, product.getId());
        verify(repository).save(product);
    }

    @Test
    void addProductRejectsInvalidDataBeforeTouchingTheRepository() {
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(computer(" ", "1000.00", 5)));
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(computer("PC", "0", 5)));
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(computer("PC", "-1", 5)));
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(computer("PC", "1000.00", -1)));
        assertThrows(IllegalArgumentException.class,
                () -> service.addProduct(Computer.builder().name("PC").availableQuantity(1).build()));

        verifyNoInteractions(repository);
    }

    @Test
    void addProductRejectsNullAndProductThatAlreadyHasAnId() {
        Computer withId = computer("PC", "1000.00", 5);
        withId.assignId(5);

        assertThrows(IllegalArgumentException.class, () -> service.addProduct(null));
        assertThrows(IllegalArgumentException.class, () -> service.addProduct(withId));

        verifyNoInteractions(repository);
    }

    // ===== removing =====

    @Test
    void removeProductDeletesItById() {
        when(repository.deleteById(3L)).thenReturn(true);

        service.removeProduct(3L);

        verify(repository).deleteById(3L);
    }

    @Test
    void removeUnknownProductFailsWithItsId() {
        when(repository.deleteById(4L)).thenReturn(false);

        ProductNotFoundException error = assertThrows(ProductNotFoundException.class, () -> service.removeProduct(4L));

        assertTrue(error.getMessage().contains("4"));
    }

    // ===== updating =====

    @Test
    void updateProductChangesNamePriceAndStockAndSavesIt() {
        Computer product = computer("PC", "1000.00", 5);
        when(repository.findById(1L)).thenReturn(Optional.of(product));

        service.updateProduct(1L, "PC Pro", new BigDecimal("1500.00"), 8);

        assertEquals("PC Pro", product.getName());
        assertEquals(new BigDecimal("1500.00"), product.getPrice());
        assertEquals(8, product.getAvailableQuantity());
        verify(repository).save(product);
    }

    @Test
    void updateUnknownProductFailsAndSavesNothing() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> service.updateProduct(9L, "PC", new BigDecimal("1.00"), 1));

        verify(repository, never()).save(any(Computer.class));
    }

    @Test
    void updateWithInvalidDataDoesNotEvenLookTheProductUp() {
        assertThrows(IllegalArgumentException.class, () -> service.updateProduct(1L, "", new BigDecimal("1.00"), 1));
        assertThrows(IllegalArgumentException.class, () -> service.updateProduct(1L, "PC", BigDecimal.ZERO, 1));
        assertThrows(IllegalArgumentException.class, () -> service.updateProduct(1L, "PC", new BigDecimal("1.00"), -1));

        verifyNoInteractions(repository);
    }

    // ===== reading =====

    @Test
    void readingGoesThroughTheRepository() {
        Computer product = computer("PC", "1000.00", 5);
        when(repository.findById(1L)).thenReturn(Optional.of(product));
        when(repository.findAll()).thenReturn(List.of(product));

        assertSame(product, service.getProductById(1L).orElseThrow());
        assertEquals(List.of(product), service.getAllProducts());
    }

    @Test
    void productTypeComesFromTheRepository() {
        when(repository.getProductType()).thenReturn(Computer.class);

        assertEquals(Computer.class, service.getProductType());
    }

    // ===== stock =====

    @Test
    void reserveTakesPiecesOutOfTheStockAndSavesTheProduct() {
        Computer product = computer("PC", "1000.00", 5);
        when(repository.findById(1L)).thenReturn(Optional.of(product));

        service.reserve(1L, 2);

        assertEquals(3, product.getAvailableQuantity());
        verify(repository).save(product);
    }

    @Test
    void reserveMoreThanAvailableFailsAndKeepsTheStock() {
        Computer product = computer("PC", "1000.00", 5);
        when(repository.findById(1L)).thenReturn(Optional.of(product));

        assertThrows(OutOfStockException.class, () -> service.reserve(1L, 6));

        assertEquals(5, product.getAvailableQuantity());
        verify(repository, never()).save(any(Computer.class));
    }

    @Test
    void reserveUnknownProductFails() {
        when(repository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> service.reserve(2L, 1));
    }

    @Test
    void releasePutsPiecesBackAndSavesTheProduct() {
        Computer product = computer("PC", "1000.00", 5);
        when(repository.findById(1L)).thenReturn(Optional.of(product));

        service.release(1L, 2);

        assertEquals(7, product.getAvailableQuantity());
        verify(repository).save(product);
    }

    @Test
    void releaseOfAProductRemovedMeanwhileIsIgnored() {
        when(repository.findById(3L)).thenReturn(Optional.empty());

        service.release(3L, 2);

        verify(repository, never()).save(any(Computer.class));
    }
}
