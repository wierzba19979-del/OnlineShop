package model;

import exception.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shopping cart of one customer. Keeps the lines, merges identical purchases, checks the stock and turns the
 * content into an {@link Order}.
 * <p>
 * Two purchases end up in one line only if they are the same product with the same configuration and the same
 * unit price. The cart is not thread-safe: it belongs to one user session.
 */
public class Cart {
    private final List<CartItem> items = new ArrayList<>();
    private final Clock clock;

    /** Creates a cart that stamps orders with the current time in UTC. */
    public Cart() {
        this(Clock.systemUTC());
    }

    /**
     * Creates a cart that takes the order time from the given clock (a fixed clock makes tests deterministic).
     *
     * @param clock source of time, must not be {@code null}
     */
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

    /**
     * Adds a product to the cart. The unit price is the product price plus the price of the chosen options. If the cart
     * already holds the same product with the same configuration and price, the quantities are added up.
     *
     * @param product       product to add
     * @param quantity      number of pieces, must be positive
     * @param configuration chosen options ({@link ProductConfiguration#none()} for products without options)
     * @throws ProductNotFoundException if the product is {@code null}
     * @throws InvalidQuantityException if the quantity is not positive
     * @throws ConfigurationException   if the configuration does not fit the product
     * @throws OutOfStockException      if the stock cannot cover the quantity together with what is already in the cart
     */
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

    /** @return a snapshot of the cart lines; changing the list does not change the cart */
    public List<CartItem> getItems() {
        return List.copyOf(items);
    }

    /**
     * Removes a line.
     *
     * @param index zero-based position of the line
     * @return {@code false} if there is no line at that position
     */
    public boolean removeItem(int index) {
        if (index < 0 || index >= items.size()) {
            return false;
        }
        items.remove(index);
        return true;
    }


    /**
     * Changes the quantity of a line. A quantity of zero or less removes the line.
     *
     * @param itemIndex   zero-based position of the line
     * @param newQuantity new number of pieces
     * @throws IllegalArgumentException if there is no line at that position
     * @throws OutOfStockException      if the stock cannot cover the new quantity
     */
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

    /** @return value of all lines before discounts */
    public BigDecimal calculateTotal() {
        return items.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Removes all lines (after the order has been placed). */
    public void clear() {
        items.clear();
    }

    /**
     * Places an order without discounts; see {@link #placeOrder(long, Customer, List)}.
     *
     * @param orderId  id of the new order
     * @param customer who orders
     * @return the new order
     */
    public Order placeOrder(long orderId, Customer customer) {
        return placeOrder(orderId, customer, List.of());
    }

    /**
     * Turns the cart into an order stamped with the time from the cart's clock. The cart is not emptied and the
     * stock is not touched; that happens when the order is processed by {@code OrderProcessor}.
     *
     * @param orderId   id of the new order
     * @param customer  who orders
     * @param discounts discounts to apply; the order total is the cart value minus their sum
     * @return the new order with status {@link OrderStatus#NEW}
     * @throws OrderProcessingException if the cart is empty
     */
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
