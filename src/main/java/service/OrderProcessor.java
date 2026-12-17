package service;

import exception.OrderProcessingException;
import lombok.RequiredArgsConstructor;
import model.Order;
import model.OrderStatus;
import repository.OrderRepository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@RequiredArgsConstructor
public class OrderProcessor {
    private final List<Order> processedOrders = new CopyOnWriteArrayList<>();
    private final OrderRepository orderRepository;
    private final ProductManager productManager;

    public synchronized void processOrder(Order order) {
        if (order == null) {
            throw OrderProcessingException.nullOrder();
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw OrderProcessingException.emptyOrder();
        }
        if (order.getStatus() != OrderStatus.NEW) {
            throw OrderProcessingException.invalidStatus(order.getId());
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
    }

    public long nextOrderId() {
        return orderRepository.nextOrderId();
    }

    public List<Order> getProcessedOrders() {
        return List.copyOf(processedOrders);
    }
}

