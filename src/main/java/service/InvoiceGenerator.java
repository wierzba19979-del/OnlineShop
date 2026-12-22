package service;

import model.CartItem;
import model.Discount;
import model.Order;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Builds the text of an invoice for an order: customer, lines, discounts and the amount to pay.
 * Orders store UTC; the date on the invoice is shown in the zone given to the constructor.
 */
public class InvoiceGenerator {
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.ENGLISH);

    private final ZoneId displayZone;

    /** Creates a generator that shows dates in {@code Europe/Warsaw}. */
    public InvoiceGenerator() {
        this(ZoneId.of("Europe/Warsaw"));
    }

    /** Orders are stored in UTC; {@code displayZone} only decides how the date is shown on the invoice. */
    public InvoiceGenerator(ZoneId displayZone) {
        if (displayZone == null) {
            throw new IllegalArgumentException("Display zone cannot be null.");
        }
        this.displayZone = displayZone;
    }

    /**
     * Builds the invoice.
     *
     * @param order order to describe
     * @return the invoice as text
     * @throws IllegalArgumentException if the order is {@code null}
     */
    public String generate(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Cannot generate invoice for null order.");
        }
        StringBuilder invoice = new StringBuilder();
        invoice.append("\n=========================================\n");
        invoice.append("                 INVOICE                 \n");
        invoice.append("=========================================\n");
        invoice.append("Order ID:    #").append(order.getId()).append("\n");
        invoice.append("Date:        ").append(order.getOrderDate().atZone(displayZone).format(DATE_FORMATTER)).append("\n");
        invoice.append("Status:      ").append(order.getStatus()).append("\n");
        invoice.append("-----------------------------------------\n");
        invoice.append("Customer:    ").append(order.getCustomer().fullName()).append("\n");
        invoice.append("Email:       ").append(order.getCustomer().email()).append("\n");
        invoice.append("Address:     ").append(order.getCustomer().shippingAddress()).append("\n");
        invoice.append("-----------------------------------------\n");
        invoice.append("Items:\n");
        for (CartItem item : order.getItems()) {
            invoice.append(String.format("- %s%n    %d x %s PLN = %s PLN%n",
                    item.getDescription(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getTotalPrice()));
        }
        invoice.append("-----------------------------------------\n");
        if (!order.getDiscounts().isEmpty()) {
            invoice.append("Subtotal:     ").append(order.getSubtotal()).append(" PLN\n");
            for (Discount discount : order.getDiscounts()) {
                invoice.append(String.format("%s: -%s PLN%n", discount.description(), discount.amount()));
            }
            invoice.append("-----------------------------------------\n");
        }
        invoice.append("TOTAL AMOUNT: ").append(order.getTotalAmount()).append(" PLN\n");
        invoice.append("=========================================\n");
        return invoice.toString();
    }
}
