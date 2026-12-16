package service;

import lombok.RequiredArgsConstructor;
import model.Order;
import model.OrderStatus;
import repository.OrderRepository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@RequiredArgsConstructor
public class OrderProcessor {
    private final List<Order> processedOrders = new CopyOnWriteArrayList<>();
    private final InvoiceGenerator invoiceGenerator;
    private final OrderRepository orderRepository;
    private final ProductManager productManager;

    public synchronized void processOrder(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order cannot be null.");
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new IllegalArgumentException("Order cannot be empty.");
        }
        if (order.getStatus() != OrderStatus.NEW) {
            throw new IllegalStateException("Only NEW orders can be processed.");
        }
        productManager.reserveOrderStock(order.getItems());
        try {
            order.markAsProcessed();
            orderRepository.save(order);
        } catch (RuntimeException exception) {
            try {
                if (order.getStatus() == OrderStatus.PROCESSED) {
                    order.markAsNew();
                }
            } catch (RuntimeException statusRollbackException) {
                exception.addSuppressed(statusRollbackException);
            }
            try {
                productManager.releaseOrderStock(order.getItems());
            } catch (RuntimeException stockRollbackException) {
                exception.addSuppressed(stockRollbackException);
            }
            throw exception;
        }
        processedOrders.add(order);
        System.out.println("Order #" + order.getId() + " processed successfully.");
        invoiceGenerator.printInvoice(order);
    }

    public long nextOrderId() {
        return orderRepository.nextOrderId();
    }

    public List<Order> getProcessedOrders() {
        return List.copyOf(processedOrders);
    }
}

