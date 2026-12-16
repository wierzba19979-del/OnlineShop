package service;

import model.CartItem;
import model.Product;

import java.math.BigDecimal;
import java.util.*;

public class ProductManager {
    private final Map<Class<? extends Product>, ProductService<? extends Product>> services;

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

    public List<Class<? extends Product>> getProductTypes() {
        return List.copyOf(services.keySet());
    }

    public synchronized void addProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null.");
        }
        addTo(serviceFor(product.getClass()), product);
    }

    public synchronized void removeProduct(Class<? extends Product> type, long id) {
        serviceFor(type).removeProduct(id);
    }

    public synchronized void updateProduct(Class<? extends Product> type, long id,
                                           String newName, BigDecimal newPrice, int newQuantity) {
        serviceFor(type).updateProduct(id, newName, newPrice, newQuantity);
    }

    public <T extends Product> Optional<T> getProduct(Class<T> type, long id) {
        return serviceFor(type).getProductById(id);
    }

    public <T extends Product> List<T> getProducts(Class<T> type) {
        return serviceFor(type).getAllProducts();
    }

    public List<Product> getAllProducts() {
        return services.values().stream()
                .<Product>flatMap(service -> service.getAllProducts().stream())
                .toList();
    }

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