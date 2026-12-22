package service;

import exception.ProductNotFoundException;
import model.Product;
import repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Business rules for one product type: validates data, assigns ids and keeps the stock consistent.
 * The data itself lives in a {@link ProductRepository}.
 *
 * @param <T> product type handled by the service
 */
public abstract class ProductService<T extends Product> {
    private final ProductRepository<T> repository;

    protected ProductService(ProductRepository<T> repository) {
        this.repository = repository;
    }

    public Class<T> getProductType() {
        return repository.getProductType();
    }

    /**
     * Validates the product, assigns the next id of this type and saves it.
     *
     * @param product product without an id
     * @throws IllegalArgumentException if the product is {@code null}, already has an id or has invalid data
     */
    public void addProduct(T product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        if (product.getId() != 0) {
            throw new IllegalArgumentException("Product already has an id; ids are assigned automatically.");
        }
        validate(product);
        product.assignId(repository.nextId());
        repository.save(product);
    }

    /** @throws ProductNotFoundException if there is no product with this id */
    public void removeProduct(long id) {
        if (!repository.deleteById(id)) {
            throw new ProductNotFoundException(id);
        }
    }

    /**
     * Changes name, price and stock of a product.
     *
     * @throws ProductNotFoundException if there is no product with this id
     * @throws IllegalArgumentException if a new value is invalid
     */
    public void updateProduct(long id, String newName, BigDecimal newPrice, int newQuantity) {
        validateCommonFields(newName, newPrice, newQuantity);
        T product = repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
        product.setName(newName);
        product.setPrice(newPrice);
        product.setAvailableQuantity(newQuantity);
        repository.save(product);
    }

    public Optional<T> getProductById(long id) {
        return repository.findById(id);
    }

    public List<T> getAllProducts() {
        return repository.findAll();
    }

    /**
     * Takes {@code quantity} pieces out of the stock.
     *
     * @throws ProductNotFoundException if there is no such product
     * @throws exception.OutOfStockException if the stock is too small
     */
    public void reserve(long productId, int quantity) {
        T product = repository.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        product.decreaseStock(quantity);
        repository.save(product);
    }

    /** Puts {@code quantity} pieces back; does nothing if the product has been removed meanwhile. */
    public void release(long productId, int quantity) {
        repository.findById(productId).ifPresent(product -> {
            product.increaseStock(quantity);
            repository.save(product);
        });
    }

    /** Validation of a new product. Subclasses can override it to add rules of their own type. */
    protected void validate(T product) {
        validateCommonFields(product.getName(), product.getPrice(), product.getAvailableQuantity());
    }

    private void validateCommonFields(String name, BigDecimal price, int quantity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Product price must be positive.");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Available quantity cannot be negative.");
        }
    }
}
