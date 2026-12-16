package service;

import exception.ProductNotFoundException;
import model.Product;
import repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public abstract class ProductService<T extends Product> {
    private final ProductRepository<T> repository;

    protected ProductService(ProductRepository<T> repository) {
        this.repository = repository;
    }

    public Class<T> getProductType() {
        return repository.getProductType();
    }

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

    public void removeProduct(long id) {
        if (!repository.deleteById(id)) {
            throw new ProductNotFoundException(id);
        }
    }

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

    public void reserve(long productId, int quantity) {
        T product = repository.findById(productId).orElseThrow(() -> new ProductNotFoundException(productId));
        product.decreaseStock(quantity);
        repository.save(product);
    }

    public void release(long productId, int quantity) {
        repository.findById(productId).ifPresent(product -> {
            product.increaseStock(quantity);
            repository.save(product);
        });
    }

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
