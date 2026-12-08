package service;

import lombok.RequiredArgsConstructor;
import model.Order;
import model.OrderStatus;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class OrderProcessor {
    private final List<Order> processedOrders = new ArrayList<>();
    private final InvoiceGenerator invoiceGenerator;

    public void processOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new IllegalStateException("Cannot process an empty order.");
        }
        if (order.getStatus() != OrderStatus.NEW) {
            throw new IllegalStateException("Order #" + order.getId() + " has already been processed or cancelled.");
        }
        order.setStatus(OrderStatus.PROCESSED);
        processedOrders.add(order);
        System.out.println("Order #" + order.getId() + " placed at: " + order.getFormattedOrderDate() + " processed successfully for customer: "
                + order.getCustomer().getFullName());
        invoiceGenerator.printInvoice(order);
    }

    public List<Order> getProcessedOrders() {
        return new ArrayList<>(processedOrders);
    }
}

