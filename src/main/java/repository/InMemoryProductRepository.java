package repository;

import model.Product;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryProductRepository<T extends Product> implements ProductRepository<T> {
    private final Class<T> productType;
    private final Map<Long, T> products = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong();

    public InMemoryProductRepository(Class<T> productType) {
        this.productType = Objects.requireNonNull(productType, "Product type cannot be null.");
    }

    @Override
    public long nextId() {
        return idSequence.incrementAndGet();
    }

    @Override
    public Class<T> getProductType() {
        return productType;
    }

    @Override
    public void save(T product) {
        validateProduct(product);
        products.put(product.getId(), product);
    }

    @Override
    public boolean saveIfAbsent(T product) {
        validateProduct(product);
        return products.putIfAbsent(product.getId(), product) == null;
    }

    @Override
    public Optional<T> findById(long id) {
        return Optional.ofNullable(products.get(id));
    }

    @Override
    public List<T> findAll() {
        return products.values().stream()
                .sorted(Comparator.comparingLong(Product::getId))
                .toList();
    }

    @Override
    public boolean deleteById(long id) {
        return products.remove(id) != null;
    }

    private void validateProduct(T product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        if (!productType.isInstance(product)) {
            throw new IllegalArgumentException("Invalid product type. Expected: " + productType.getSimpleName());
        }
    }
}
