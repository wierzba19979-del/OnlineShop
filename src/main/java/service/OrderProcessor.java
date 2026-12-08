package service;

import exception.OrderProcessingException;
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
            throw OrderProcessingException.nullOrder();
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw OrderProcessingException.emptyOrder();
        }
        if (order.getStatus() != OrderStatus.NEW) {
            throw OrderProcessingException.invalidStatus(order.getId());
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

