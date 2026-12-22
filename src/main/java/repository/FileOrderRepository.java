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

/**
 * Saves orders as text lines appended to a file. Each line starts with {@code Order #<id> |}, which is also
 * how the last used id is found at start-up, so ids continue after a restart.
 * <p>
 * Saving is {@code synchronized} and ids come from an atomic counter, so many threads can save orders at once.
 * The order date is written in UTC (ISO-8601). Separators and line breaks in user text are replaced so one
 * order is always exactly one line.
 */
public class FileOrderRepository implements OrderRepository {
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^Order #(\\d+) \\|");
    private final Path filePath;
    private final AtomicLong lastOrderId;

    public FileOrderRepository() {
        this("orders.txt");
    }

    /**
     * @param fileName file the orders are appended to; created on the first save
     */
    public FileOrderRepository(String fileName) {
        this.filePath = Path.of(fileName);
        this.lastOrderId = new AtomicLong(findLastOrderId());
    }

    @Override
    public long nextOrderId() {
        return lastOrderId.incrementAndGet();
    }


    private long findLastOrderId() {
        long max = 0;
        for (String line : findAllRawRecords()) {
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
        String discountsSummary = order.getDiscounts().stream()
                .map(discount -> clean(discount.description()) + ": -" + discount.amount() + " PLN")
                .collect(Collectors.joining("; "));
        String record = String.format("Order #%d | Date: %s | Customer: %s (%s) | Address: %s | Items: [%s] | Discounts: [%s] | Total: %s PLN | Status: %s%n",
                order.getId(),
                order.getFormattedOrderDate(),
                clean(order.getCustomer().fullName()),
                clean(order.getCustomer().email()),
                clean(order.getCustomer().shippingAddress()),
                itemsSummary,
                discountsSummary,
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
        return clean(item.getDescription())
                + " | Quantity: " + item.getQuantity()
                + " | Unit price: " + item.getUnitPrice()
                + " PLN | Total: " + item.getTotalPrice()
                + " PLN";
    }
}
