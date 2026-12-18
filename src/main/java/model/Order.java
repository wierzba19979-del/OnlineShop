package model;

import lombok.Getter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Getter
@ToString
public class Order {
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final long id;
    private final Customer customer;
    private final List<CartItem> items;
    private final List<Discount> discounts;
    private final BigDecimal totalAmount;
    private final LocalDateTime orderDate;
    private volatile OrderStatus status;

    public Order(long id, Customer customer, List<CartItem> items, BigDecimal totalAmount) {
        this(id, customer, items, List.of(), totalAmount);
    }

    public Order(long id, Customer customer, List<CartItem> items, List<Discount> discounts, BigDecimal totalAmount) {
        if(id<=0){
            throw new IllegalArgumentException("Order id must be positive");
        }
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order items cannot be empty.");
        }
        if (totalAmount == null || totalAmount.signum() < 0) {
            throw new IllegalArgumentException("Total amount cannot be null or negative.");
        }
        if (discounts == null) {
            throw new IllegalArgumentException("Discounts cannot be null.");
        }
        BigDecimal itemsTotal = items.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountsTotal = discounts.stream()
                .map(Discount::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (discountsTotal.compareTo(itemsTotal) > 0) {
            throw new IllegalArgumentException("Discounts cannot exceed the value of the items.");
        }
        BigDecimal calculatedTotal = itemsTotal.subtract(discountsTotal);
        if (calculatedTotal.compareTo(totalAmount) != 0) {
            throw new IllegalArgumentException("Order total does not match items total.");
        }
        this.id = id;
        this.customer = customer;
        this.items = items.stream()
                .map(CartItem::new)
                .toList();
        this.discounts = List.copyOf(discounts);
        this.totalAmount = totalAmount;
        this.orderDate = LocalDateTime.now();
        this.status = OrderStatus.NEW;
    }

    public synchronized void markAsProcessed() {
        if (this.status != OrderStatus.NEW) {
            throw new IllegalStateException("Only NEW orders can be processed.");
        }
        this.status = OrderStatus.PROCESSED;
    }

    public synchronized void markAsNew() {
        if (this.status != OrderStatus.PROCESSED) {
            throw new IllegalStateException("Only PROCESSED orders can be reset to NEW.");
        }
        this.status = OrderStatus.NEW;
    }

    public String getFormattedOrderDate() {
        return orderDate.format(DATE_FORMATTER);
    }

    /** Value of the items before discounts. */
    public BigDecimal getSubtotal() {
        return items.stream().map(CartItem::getTotalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
