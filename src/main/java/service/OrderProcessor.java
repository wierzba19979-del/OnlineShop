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

/**
 * Processes orders: reserves the stock, marks the order as processed and saves it, all or nothing.
 * <p>
 * Orders can be processed from many threads at the same time (see {@link #processOrder(Order)}), or handed to an
 * {@link Executor} with {@link #processAsync(Order)} and {@link #processAll(List)}.
 */
public class OrderProcessor {
    private final List<Order> processedOrders = new CopyOnWriteArrayList<>();
    private final OrderRepository orderRepository;
    private final ProductManager productManager;
    private final Executor executor;

    /**
     * @param orderRepository where processed orders are saved
     * @param productManager  owner of the stock
     * @param executor        runs the asynchronous methods; its owner shuts it down
     */
    public OrderProcessor(OrderRepository orderRepository, ProductManager productManager, Executor executor) {
        this.orderRepository = orderRepository;
        this.productManager = productManager;
        this.executor = executor;
    }

    /**
     * Processes the order on the calling thread: reserves the stock, marks the order as processed and saves it.
     * If saving fails, the status and the stock are restored before the exception is rethrown (a failure of the
     * rollback itself is attached as a suppressed exception).
     * <p>
     * Safe to call from many threads. Different orders are processed in parallel; the same order is locked while
     * it is processed, so it can never be processed twice. Stock reservation is atomic in {@link ProductManager}.
     *
     * @param order order to process
     * @throws OrderProcessingException if the order is {@code null}, empty or not {@link model.OrderStatus#NEW}
     * @throws exception.OutOfStockException if the stock is too small
     * @throws exception.DataPersistenceException if the order cannot be saved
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
     * Processes the order on the executor, without blocking the caller.
     *
     * @param order order to process
     * @return a future that completes with the processed order, or exceptionally with the same exception
     *         {@link #processOrder(Order)} would throw (wrapped in a {@link CompletionException} by {@code join()})
     */
    public CompletableFuture<Order> processAsync(Order order) {
        return CompletableFuture.supplyAsync(() -> {
            processOrder(order);
            return order;
        }, executor);
    }

    /**
     * Processes all orders concurrently and waits until every one has finished. One failing order does not stop
     * the others.
     *
     * @param orders orders to process
     * @return one result per order, in the order of the input list
     * @throws IllegalArgumentException if the list is {@code null}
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

    /** @return a new unique order id from the order repository */
    public long nextOrderId() {
        return orderRepository.nextOrderId();
    }

    /** @return a snapshot of the orders processed successfully by this processor */
    public List<Order> getProcessedOrders() {
        return List.copyOf(processedOrders);
    }

    private static Throwable rootCause(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
    }
}
