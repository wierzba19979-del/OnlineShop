package service;

import exception.OrderProcessingException;
import model.Order;
import model.OrderStatus;
import repository.OrderRepository;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;

public class OrderProcessor {
    private final List<Order> processedOrders = new CopyOnWriteArrayList<>();
    private final OrderRepository orderRepository;
    private final ProductManager productManager;
    private final Executor executor;

    public OrderProcessor(OrderRepository orderRepository, ProductManager productManager, Executor executor) {
        this.orderRepository = orderRepository;
        this.productManager = productManager;
        this.executor = executor;
    }

    /**
     * Processes the order on the calling thread. Safe to call from many threads at once: different orders are
     * processed in parallel, while one order can never be processed twice (it is locked while it is processed).
     */
    public void processOrder(Order order) {
        if (order == null) {
            throw OrderProcessingException.nullOrder();
        }
        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw OrderProcessingException.emptyOrder();
        }
        synchronized (order) {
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
        }
        processedOrders.add(order);
    }

    /**
     * Processes the order on the executor. The returned future completes with the processed order, or
     * exceptionally with the same exception {@link #processOrder(Order)} would throw.
     */
    public CompletableFuture<Order> processAsync(Order order) {
        return CompletableFuture.supplyAsync(() -> {
            processOrder(order);
            return order;
        }, executor);
    }

    /**
     * Processes all orders concurrently and waits for all of them. One failing order does not stop the others;
     * the result list has one entry per order, in the order of the input list.
     */
    public List<OrderProcessingResult> processAll(List<Order> orders) {
        if (orders == null) {
            throw new IllegalArgumentException("Orders cannot be null.");
        }
        List<CompletableFuture<OrderProcessingResult>> futures = orders.stream()
                .map(order -> processAsync(order)
                        .handle((processed, error) -> new OrderProcessingResult(order, rootCause(error))))
                .toList();
        return futures.stream().map(CompletableFuture::join).toList();
    }

    public long nextOrderId() {
        return orderRepository.nextOrderId();
    }

    public List<Order> getProcessedOrders() {
        return List.copyOf(processedOrders);
    }

    private static Throwable rootCause(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
    }
}
