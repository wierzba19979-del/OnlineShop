package repository;

import model.Order;

import java.util.List;

public interface OrderRepository {
    long nextOrderId();
    void save(Order order);
    List<String> findAllRawRecords();
}
