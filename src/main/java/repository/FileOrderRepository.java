package repository;

import exception.DataPersistenceException;
import model.CartItem;
import model.Order;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class FileOrderRepository implements OrderRepository {
    private final Path filePath;

    public FileOrderRepository() {
        this.filePath = Path.of("orders.txt");
    }

    public FileOrderRepository(String fileName) {
        this.filePath = Path.of(fileName);
    }

    @Override
    public synchronized void save(Order order) {
        String itemsSummary = order.getItems().stream()
                .map(this::formatCartItem)
                .collect(Collectors.joining("; "));
        String record = String.format("Order #%d | Date: %s | Customer: %s (%s) | Address: %s | Items: [%s] | Total: %s PLN | Status: %s%n",
                order.getId(),
                order.getFormattedOrderDate(),
                order.getCustomer().getFullName(),
                order.getCustomer().getEmail(),
                order.getCustomer().getShippingAddress(),
                itemsSummary,
                order.getTotalAmount(),
                order.getStatus());
        try {
            Files.writeString(filePath, record, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new DataPersistenceException(order.getId(), e);
        }
    }

    @Override
    public List<String> findAllRawRecords() {
        if (!Files.exists(filePath)) {
            return Collections.emptyList();
        }
        try {
            return Files.readAllLines(filePath);
        } catch (IOException e) {
            throw new DataPersistenceException(e);
        }
    }

    private String formatCartItem(CartItem item) {
        return item.getProduct().getName()
                + " | Configuration: " + item.getConfiguration()
                + " | Quantity: " + item.getQuantity()
                + " | Unit price: " + item.getUnitPrice()
                + " PLN | Total: " + item.getTotalPrice()
                + " PLN";
    }
}
