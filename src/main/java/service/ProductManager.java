package service;

import exception.DuplicateProductException;
import exception.ProductNotFoundException;
import model.Product;

import java.math.BigDecimal;
import java.util.*;

public class ProductManager {
    private final Map<Long, Product> products = new HashMap<>();

    public void addProduct(Product product){
        if(product == null){
            throw new IllegalArgumentException("Product cannot be null.");
        }
        if(products.containsKey(product.getId())){
            throw new DuplicateProductException(product.getId());
        }
        products.put(product.getId(), product);
    }

    public boolean removeProduct(long id){
        return products.remove(id) != null;
    }

    public void updateProduct(long id, String newName, BigDecimal newPrice, int newQuantity) {
        Product existingProduct = getProductById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        existingProduct.setName(newName);
        existingProduct.setPrice(newPrice);
        existingProduct.setAvailableQuantity(newQuantity);
    }

    public Optional<Product> getProductById(long id) {
        return Optional.ofNullable(products.get(id));
    }

    public List<Product> getAllProducts() {
        return new ArrayList<>(products.values());
    }

    public void displayAllProducts() {
        if (products.isEmpty()) {
            System.out.println("No products available in the shop.");
            return;
        }
        System.out.println("=== Available Products ===");
        products.values().forEach(System.out::println);
    }
}
