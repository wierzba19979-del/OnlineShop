package service;

import exception.DuplicateProductException;
import exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import model.Product;
import repository.ProductRepository;

import java.math.BigDecimal;
import java.util.*;

@RequiredArgsConstructor
public class ProductManager {
    private final ProductRepository productRepository;

    public void addProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        if (!productRepository.saveIfAbsent(product)) {
            throw new DuplicateProductException(product.getId());
        }
    }

    public void removeProduct(long id) {
        if (!productRepository.deleteById(id)) {
            throw new ProductNotFoundException(id);
        }
    }

    public void updateProduct(long id, String newName, BigDecimal newPrice, int newQuantity) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        if (newPrice == null || newPrice.signum() < 0) {
            throw new IllegalArgumentException("Product price cannot be negative.");
        }
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Available quantity cannot be negative.");
        }
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        product.setName(newName);
        product.setPrice(newPrice);
        product.setAvailableQuantity(newQuantity);
    }

    public Optional<Product> getProductById(long id) {
        return productRepository.findById(id);
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }
}
