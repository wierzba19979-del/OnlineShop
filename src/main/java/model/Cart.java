package model;

import exception.InvalidQuantityException;
import exception.OrderProcessingException;
import exception.OutOfStockException;
import exception.ProductNotFoundException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Cart {
    private final List<CartItem> items = new ArrayList<>();

    public void addProduct(Product product, int quantity, Map<String, String> configuration, BigDecimal unitPrice) {
        if (product == null) {
            throw new ProductNotFoundException();
        }
        if (quantity <= 0) {
            throw new InvalidQuantityException(quantity);
        }
        if (configuration == null
                || configuration.entrySet().stream()
                .anyMatch(entry -> entry.getKey() == null || entry.getValue() == null)
                || unitPrice == null
                || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Invalid configuration or unit price.");
        }
        int totalRequestedQuantity = items.stream()
                .filter(item -> item.getProduct().getId() == product.getId())
                .mapToInt(CartItem::getQuantity)
                .sum() + quantity;
        if (product.getAvailableQuantity() < totalRequestedQuantity) {
            throw new OutOfStockException(
                    product.getName(),
                    product.getAvailableQuantity(),
                    totalRequestedQuantity
            );
        }
        Optional<CartItem> existingItem = items.stream()
                .filter(item -> item.getProduct().getId() == product.getId())
                .filter(item -> item.getConfiguration().equals(configuration))
                .filter(item -> item.getUnitPrice().compareTo(unitPrice) == 0)
                .findFirst();
        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + quantity);
        } else {
            items.add(new CartItem(product, quantity, configuration, unitPrice));
        }
    }

    public List<CartItem> getItems() {
        return List.copyOf(items);
    }

    public boolean removeItem(int index) {
        if (index < 0 || index >= items.size()) {
            return false;
        }
        items.remove(index);
        return true;
    }


    public void updateQuantity(int itemIndex, int newQuantity) {
        if (itemIndex < 0 || itemIndex >= items.size()) {
            throw new IllegalArgumentException("Invalid cart item index.");
        }
        if (newQuantity <= 0) {
            removeItem(itemIndex);
            return;
        }
        CartItem item = items.get(itemIndex);
        Product product = item.getProduct();
        int otherItemsQuantity = items.stream()
                .filter(i -> i.getProduct().getId() == product.getId())
                .filter(i -> i != item)
                .mapToInt(CartItem::getQuantity)
                .sum();
        int totalRequestedQuantity = Math.addExact(otherItemsQuantity, newQuantity);
        if (product.getAvailableQuantity() < totalRequestedQuantity) {
            throw new OutOfStockException(
                    product.getName(),
                    product.getAvailableQuantity(),
                    totalRequestedQuantity
            );
        }
        item.setQuantity(newQuantity);
    }

    public BigDecimal calculateTotal() {
        return items.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void clear() {
        items.clear();
    }

    public void viewCart() {
        if (items.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }
        System.out.println("=== Shopping Cart ===");
        items.forEach(item -> System.out.printf(
                "- %s | Configuration: %s | %d x %s PLN = %s PLN%n",
                item.getProduct().getName(),
                item.getConfiguration(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTotalPrice()
        ));
        System.out.println("Total: " + calculateTotal() + " PLN\n");
    }

    public Order placeOrder(Customer customer) {
        if (items.isEmpty()) {
            throw OrderProcessingException.emptyCart();
        }
        return new Order(customer, items, calculateTotal());
    }
}
