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
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class FileOrderRepository implements OrderRepository {
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^Order #(\\d+) \\|");
    private final Path filePath;
    private final AtomicLong lastOrderId;

    public FileOrderRepository() { this("orders.txt"); }

    public FileOrderRepository(String fileName) {
        this.filePath = Path.of(fileName);
        this.lastOrderId = new AtomicLong(findLastOrderId());
    }
    @Override
    public long nextOrderId() { return lastOrderId.incrementAndGet(); }


    private long findLastOrderId() {
        long max = 0;
        for (String line : findAllRawRecords()){
            Matcher matcher = ORDER_ID_PATTERN.matcher(line);
            if (matcher.find()) max = Math.max(max, Long.parseLong(matcher.group(1)));
        }
        return max;
    }

    private static String clean(String text) {
        return text == null ? "" : text.replace('|', '/').replace(';', ',').replaceAll("[\\r\\n]+", " ").trim();
    }

    @Override
    public synchronized void save(Order order) {
        String itemsSummary = order.getItems().stream()
                .map(this::formatCartItem)
                .collect(Collectors.joining("; "));
        String record = String.format("Order #%d | Date: %s | Customer: %s (%s) | Address: %s | Items: [%s] | Total: %s PLN | Status: %s%n",
                order.getId(),
                order.getFormattedOrderDate(),
                clean(order.getCustomer().getFullName()),
                clean(order.getCustomer().getEmail()),
                clean(order.getCustomer().getShippingAddress()),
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
                + clean(item.getDescription())
                + " | Quantity: " + item.getQuantity()
                + " | Unit price: " + item.getUnitPrice()
                + " PLN | Total: " + item.getTotalPrice()
                + " PLN";
    }
}
