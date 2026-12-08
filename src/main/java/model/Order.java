package model;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ToString
public class Order {
    private final long id;
    private final Customer customer;
    private final List<CartItem> items;
    private final BigDecimal totalAmount;
    private final LocalDateTime orderDate;
    private OrderStatus status;

    public Order(long id, Customer customer, List<CartItem> items, BigDecimal totalAmount) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order items cannot be empty.");
        }
        this.id = id;
        this.customer = customer;
        this.items = new ArrayList<>(items);
        this.totalAmount = totalAmount;
        this.orderDate = LocalDateTime.now();
        this.status = OrderStatus.NEW;
    }

    public String getFormattedOrderDate() {
        return orderDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
