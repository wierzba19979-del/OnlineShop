package model;

import lombok.Getter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Getter
public class Cart {
    private final List<CartItem> items = new ArrayList<>();

    public void addProduct(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0.");
        }
        if (product.getAvailableQuantity() < quantity) {
            throw new IllegalArgumentException("Not enough stock for product: " + product.getName());
        }
        if (product instanceof Configurable configurableProduct) {
            configurableProduct.configure();
        }
        Optional<CartItem> existingItem = items.stream()
                .filter(item -> item.getProduct().getId() == product.getId())
                .findFirst();
        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            int newQuantity = item.getQuantity() + quantity;
            if (product.getAvailableQuantity() < newQuantity) {
                throw new IllegalArgumentException("Not enough stock to add more of: " + product.getName());
            }
            item.setQuantity(newQuantity);
        } else {
            items.add(new CartItem(product, quantity));
        }
    }

    public boolean removeProduct(long productId) {
        return items.removeIf(item -> item.getProduct().getId() == productId);
    }

    public void updateQuantity(long productId, int newQuantity) {
        if (newQuantity <= 0) {
            removeProduct(productId);
            return;
        }
        CartItem item = items.stream()
                .filter(i -> i.getProduct().getId() == productId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart."));

        if (item.getProduct().getAvailableQuantity() < newQuantity) {
            throw new IllegalArgumentException("Not enough stock available.");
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
        items.forEach(item -> System.out.printf("- %s | %d x %s PLN = %s PLN%n",
                item.getProduct().getName(),
                item.getQuantity(),
                item.getProduct().getPrice(),
                item.getTotalPrice()));
        System.out.println("Total: " + calculateTotal() + " PLN\n");
    }

    public Order placeOrder(long orderId, Customer customer) {
        if (items.isEmpty()) {
            throw new IllegalStateException("Cannot place order: cart is empty.");
        }
        for (CartItem item : items) {
            Product product = item.getProduct();
            if (product.getAvailableQuantity() < item.getQuantity()) {
                throw new IllegalStateException("Insufficient stock for: " + product.getName());
            }
            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
        }
        Order order = new Order(orderId, customer, items, calculateTotal());
        System.out.println("Order #" + orderId + " placed successfully! Total paid: " + order.getTotalAmount() + " PLN");
        clear();
        return order;
    }
}
