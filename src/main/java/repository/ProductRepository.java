package repository;

import model.Product;

import java.util.List;
import java.util.Optional;

/**
 * Storage of the products of one type.
 *
 * @param <T> product type
 */
public interface ProductRepository<T extends Product> {
    /** @return the next free id of this type (starts at 1) */
    long nextId();

    /** @return the product type stored here */
    Class<T> getProductType();

    /** Stores the product, replacing one with the same id. */
    void save(T product);

    /** @return the product, or empty if there is none with this id */
    Optional<T> findById(long id);

    /** @return all products, ordered by id */
    List<T> findAll();

    /** @return {@code false} if there was no such product */
    boolean deleteById(long id);
}

