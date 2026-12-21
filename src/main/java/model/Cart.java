package model;

import exception.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Cart {
    private final List<CartItem> items = new ArrayList<>();
    private final Clock clock;

    public Cart() {
        this(Clock.systemUTC());
    }

    public Cart(Clock clock) {
        if (clock == null) {
            throw new IllegalArgumentException("Clock cannot be null.");
        }
        this.clock = clock;
    }

    /** Fails if the stock cannot cover {@code quantity} more pieces on top of what the cart already holds. */
    public void ensureAvailable(Product product, int quantity) {
        int totalRequestedQuantity = items.stream()
                .filter(item -> item.getProduct().isSameProductAs(product))
                .mapToInt(CartItem::getQuantity)
                .sum() + quantity;
        if (product.getAvailableQuantity() < totalRequestedQuantity) {
            throw new OutOfStockException(
                    product.getName(),
                    product.getAvailableQuantity(),
                    totalRequestedQuantity
            );
        }
    }

    public void addProduct(Product product, int quantity, ProductConfiguration configuration) {
        if (product == null) {
            throw new ProductNotFoundException();
        }
        if (quantity <= 0) {
            throw new InvalidQuantityException(quantity);
        }
        if (!product.acceptsConfiguration(configuration)) {
            throw new ConfigurationException("Invalid configuration for product '" + product.getName() + "'.");
        }
        BigDecimal unitPrice = product.getPrice().add(configuration.extraPrice());
        ensureAvailable(product, quantity);
        Optional<CartItem> existingItem = items.stream()
                .filter(item -> item.getProduct().isSameProductAs(product))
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
                .filter(i -> i.getProduct().isSameProductAs(product))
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

    public Order placeOrder(long orderId, Customer customer) {
        return placeOrder(orderId, customer, List.of());
    }

    public Order placeOrder(long orderId, Customer customer, List<Discount> discounts) {
        if (items.isEmpty()) {
            throw OrderProcessingException.emptyCart();
        }
        BigDecimal discountsTotal = discounts.stream()
                .map(Discount::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Order(orderId, customer, items, discounts,
                calculateTotal().subtract(discountsTotal), clock.instant());
    }
}
