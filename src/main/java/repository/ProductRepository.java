package repository;

import model.Product;

import java.util.List;
import java.util.Optional;

public interface ProductRepository {
    void save(Product product);
    boolean saveIfAbsent(Product product);
    Optional<Product> findById(long id);
    List<Product> findAll();
    boolean deleteById(long id);
}

