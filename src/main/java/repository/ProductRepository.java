package repository;

import model.Product;

import java.util.List;
import java.util.Optional;

public interface ProductRepository<T extends Product> {
    long nextId();

    Class<T> getProductType();

    void save(T product);

    boolean saveIfAbsent(T product);

    Optional<T> findById(long id);

    List<T> findAll();

    boolean deleteById(long id);
}

