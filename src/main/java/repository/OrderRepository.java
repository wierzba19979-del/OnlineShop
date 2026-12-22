package repository;

import model.Order;

import java.util.List;

/** Storage of orders. */
public interface OrderRepository {
    /** @return a new unique order id */
    long nextOrderId();
    /**
     * Stores the order.
     *
     * @throws exception.DataPersistenceException if the order cannot be stored
     */
    void save(Order order);
    /**
     * @return all stored orders as text lines, empty if nothing has been stored yet
     * @throws exception.DataPersistenceException if the records cannot be read
     */
    List<String> findAllRawRecords();
}
