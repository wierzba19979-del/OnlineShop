package service;

import model.CartItem;
import model.Product;

import java.math.BigDecimal;
import java.util.*;

/**
 * Facade over the product services, one per product type. Callers address a product by its type and id
 * (ids are only unique within a type).
 * <p>
 * The methods that change data are {@code synchronized}, so adding products and reserving stock for orders
 * never interleave.
 */
public class ProductManager {
    private final Map<Class<? extends Product>, ProductService<? extends Product>> services;

    /**
     * Creates the manager.
     *
     * @param productServices one service per product type, at least one
     * @throws IllegalArgumentException if the list is empty, contains {@code null} or two services of one type
     */
    public ProductManager(List<ProductService<? extends Product>> productServices) {
        if (productServices == null || productServices.isEmpty()) {
            throw new IllegalArgumentException("At least one product service is required.");
        }
        Map<Class<? extends Product>, ProductService<? extends Product>> map = new LinkedHashMap<>();
        for (ProductService<? extends Product> service : productServices) {
            if (service == null) {
                throw new IllegalArgumentException("Product service cannot be null.");
            }
            if (map.putIfAbsent(service.getProductType(), service) != null) {
                throw new IllegalArgumentException(
                        "Duplicate service for type: " + service.getProductType().getSimpleName());
            }
        }
        this.services = Collections.unmodifiableMap(map);
    }

    /** @return the product types the shop sells, in registration order */
    public List<Class<? extends Product>> getProductTypes() {
        return List.copyOf(services.keySet());
    }

    /**
     * Adds a product; it gets the next free id of its type.
     *
     * @param product new product, without an id
     * @throws IllegalArgumentException if the product is {@code null}, invalid, already has an id or its type is not registered
     */
    public synchronized void addProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        addTo(serviceFor(product.getClass()), product);
    }

    /**
     * Removes a product.
     *
     * @param type product type
     * @param id   product id within that type
     * @throws exception.ProductNotFoundException if there is no such product
     */
    public synchronized void removeProduct(Class<? extends Product> type, long id) {
        serviceFor(type).removeProduct(id);
    }

    /**
     * Changes the name, price and stock of a product.
     *
     * @param type        product type
     * @param id          product id within that type
     * @param newName     new name, not blank
     * @param newPrice    new price, positive
     * @param newQuantity new stock level, not negative
     * @throws exception.ProductNotFoundException if there is no such product
     * @throws IllegalArgumentException if a new value is invalid
     */
    public synchronized void updateProduct(Class<? extends Product> type, long id,
                                           String newName, BigDecimal newPrice, int newQuantity) {
        serviceFor(type).updateProduct(id, newName, newPrice, newQuantity);
    }

    /** @return the product, or empty if there is none with this id */
    public <T extends Product> Optional<T> getProduct(Class<T> type, long id) {
        return serviceFor(type).getProductById(id);
    }

    /** @return all products of the type, ordered by id */
    public <T extends Product> List<T> getProducts(Class<T> type) {
        return serviceFor(type).getAllProducts();
    }

    /** @return all products of all types */
    public List<Product> getAllProducts() {
        return services.values().stream()
                .<Product>flatMap(service -> service.getAllProducts().stream())
                .toList();
    }

    /**
     * Takes the ordered quantities out of the stock. All or nothing: if one product cannot be covered, everything
     * reserved so far is put back and the exception is rethrown. Lines of the same product are summed first.
     *
     * @param items order lines
     * @throws exception.OutOfStockException       if the stock is too small
     * @throws exception.ProductNotFoundException  if a product no longer exists
     * @throws IllegalArgumentException  if the list is empty or contains an invalid line
     */
    public synchronized void reserveOrderStock(List<CartItem> items) {
        Map<ProductKey, Integer> requested = sumByProduct(items);
        List<Map.Entry<ProductKey, Integer>> reserved = new ArrayList<>();
        try {
            for (Map.Entry<ProductKey, Integer> entry : requested.entrySet()) {
                ProductKey key = entry.getKey();
                serviceFor(key.type()).reserve(key.id(), entry.getValue());
                reserved.add(entry);
            }
        } catch (RuntimeException e) {
            reserved.forEach(entry -> serviceFor(entry.getKey().type())
                    .release(entry.getKey().id(), entry.getValue()));
            throw e;
        }
    }

    /**
     * Puts the ordered quantities back into the stock; the opposite of {@link #reserveOrderStock(List)}.
     *
     * @param items order lines
     */
    public synchronized void releaseOrderStock(List<CartItem> items) {
        sumByProduct(items).forEach((key, quantity) ->
                serviceFor(key.type()).release(key.id(), quantity));
    }

    private Map<ProductKey, Integer> sumByProduct(List<CartItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Order items cannot be empty.");
        }
        Map<ProductKey, Integer> sums = new LinkedHashMap<>();
        for (CartItem item : items) {
            if (item == null || item.getProduct() == null || item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Invalid order item.");
            }
            sums.merge(new ProductKey(item.getProduct().getClass(), item.getProduct().getId()),
                    item.getQuantity(), Math::addExact);
        }
        return sums;
    }

    private <T extends Product> void addTo(ProductService<T> service, Product product) {
        service.addProduct(service.getProductType().cast(product));
    }

    @SuppressWarnings("unchecked")
    private <T extends Product> ProductService<T> serviceFor(Class<T> type) {
        ProductService<? extends Product> service = services.get(type);
        if (service == null) {
            throw new IllegalArgumentException("No service registered for product type: " + type.getSimpleName());
        }
        return (ProductService<T>) service;
    }

    private record ProductKey(Class<? extends Product> type, long id) { }
}