package service;

import exception.DuplicateProductException;
import exception.OutOfStockException;
import exception.ProductNotFoundException;
import model.CartItem;
import model.Product;
import repository.ProductRepository;

import java.math.BigDecimal;
import java.util.*;

public class ProductManager {
    private final List<ProductRepository<? extends Product>> repositories;

    public ProductManager(List<ProductRepository<? extends Product>> repositories) {
        if (repositories == null || repositories.isEmpty()) {
            throw new IllegalArgumentException("At least one repository is required.");
        }
        Set<Class<?>> registeredTypes = new HashSet<>();
        for (ProductRepository<? extends Product> repository : repositories) {
            if (repository == null) {
                throw new IllegalArgumentException("Repository cannot be null.");
            }
            if (!registeredTypes.add(repository.getProductType())) {
                throw new IllegalArgumentException(
                        "Duplicate repository for type: "
                                + repository.getProductType().getSimpleName()
                );
            }
        }
        this.repositories = List.copyOf(repositories);
    }

    public synchronized <T extends Product> void addProduct(T product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        if (getProductById(product.getId()).isPresent()) {
            throw new DuplicateProductException(product.getId());
        }
        ProductRepository<T> repository = getRepositoryFor(product);
        if (!repository.saveIfAbsent(product)) {
            throw new DuplicateProductException(product.getId());
        }
    }

    public synchronized void removeProduct(long id) {
        boolean removed = repositories.stream().anyMatch(repo -> repo.deleteById(id));
        if (!removed) {
            throw new ProductNotFoundException(id);
        }
    }

    public synchronized void updateProduct(long id, String newName, BigDecimal newPrice, int newQuantity) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        if (newPrice == null || newPrice.signum() <= 0) {
            throw new IllegalArgumentException("Product price must be positive.");
        }
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Available quantity cannot be negative.");
        }
        Product product = getProductById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        product.setName(newName);
        product.setPrice(newPrice);
        int currentQuantity = product.getAvailableQuantity();
        if (newQuantity > currentQuantity) {
            product.increaseStock(newQuantity - currentQuantity);
        } else if (newQuantity < currentQuantity) {
            product.decreaseStock(currentQuantity - newQuantity);
        }
        getRepositoryFor(product).save(product);
    }

    public Optional<Product> getProductById(long id) {
        return repositories.stream()
                .map(repo -> repo.findById(id))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .map(product -> (Product) product);
    }

    public List<Product> getAllProducts() {
        return repositories.stream()
                .flatMap(repo -> repo.findAll().stream())
                .map(Product.class::cast)
                .sorted(Comparator.comparingLong(Product::getId))
                .toList();
    }

    public <T extends Product> List<T> getProductsByType(Class<T> productType) {
        return repositories.stream()
                .filter(repo -> repo.getProductType().equals(productType))
                .flatMap(repo -> repo.findAll().stream())
                .map(productType::cast)
                .toList();
    }

    @SuppressWarnings("unchecked")
    private <T extends Product> ProductRepository<T> getRepositoryFor(T product) {
        return (ProductRepository<T>) repositories.stream()
                .filter(repo -> repo.getProductType().equals(product.getClass()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No repository registered for product type: " + product.getClass().getSimpleName()));
    }

    public synchronized void reserveOrderStock(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order items cannot be empty.");
        }
        Map<Long, Integer> requestedQuantities = new HashMap<>();
        for (CartItem item : items) {
            if (item == null || item.getProduct() == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Invalid order item.");
            }
            requestedQuantities.merge(
                    item.getProduct().getId(),
                    item.getQuantity(),
                    Math::addExact
            );
        }
        Map<Long, Product> productsToReserve = new HashMap<>();
        for (Map.Entry<Long, Integer> entry : requestedQuantities.entrySet()) {
            Product product = getProductById(entry.getKey())
                    .orElseThrow(() -> new ProductNotFoundException(entry.getKey()));
            if (product.getAvailableQuantity() < entry.getValue()) {
                throw new OutOfStockException(product.getName(), product.getAvailableQuantity(), entry.getValue());
            }
            productsToReserve.put(entry.getKey(), product);
        }
        for (Map.Entry<Long, Integer> entry : requestedQuantities.entrySet()) {
            productsToReserve.get(entry.getKey())
                    .decreaseStock(entry.getValue());
        }
    }

    public synchronized void releaseOrderStock(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order items cannot be empty.");
        }
        Map<Long, Integer> quantities = new HashMap<>();
        for (CartItem item : items) {
            if (item == null || item.getProduct() == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Invalid order item.");
            }
            quantities.merge(
                    item.getProduct().getId(),
                    item.getQuantity(),
                    Math::addExact
            );
        }
        Map<Long, Product> products = new HashMap<>();
        for (Long productId : quantities.keySet()) {
            Product product = getProductById(productId)
                    .orElseThrow(() -> new ProductNotFoundException(productId));
            products.put(productId, product);
        }
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) {
            products.get(entry.getKey()).increaseStock(entry.getValue());
        }
    }
}
