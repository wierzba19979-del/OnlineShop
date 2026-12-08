package service;

import model.CartItem;
import model.Order;

import java.time.format.DateTimeFormatter;

public class InvoiceGenerator {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public String generate(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Cannot generate invoice for null order.");
        }
        StringBuilder invoice = new StringBuilder();
        invoice.append("\n=========================================\n");
        invoice.append("                 INVOICE                 \n");
        invoice.append("=========================================\n");
        invoice.append("Order ID:    #").append(order.getId()).append("\n");
        invoice.append("Date:        ").append(order.getOrderDate().format(DATE_FORMATTER)).append("\n");
        invoice.append("Status:      ").append(order.getStatus()).append("\n");
        invoice.append("-----------------------------------------\n");
        invoice.append("Customer:    ").append(order.getCustomer().getFullName()).append("\n");
        invoice.append("Email:       ").append(order.getCustomer().getEmail()).append("\n");
        invoice.append("Address:     ").append(order.getCustomer().getShippingAddress()).append("\n");
        invoice.append("-----------------------------------------\n");
        invoice.append("Items:\n");
        for (CartItem item : order.getItems()) {
            invoice.append(String.format("- %-20s | %d x %s PLN = %s PLN%n",
                    item.getProduct().getName(),
                    item.getQuantity(),
                    item.getProduct().getPrice(),
                    item.getTotalPrice()));
        }
        invoice.append("-----------------------------------------\n");
        invoice.append("TOTAL AMOUNT: ").append(order.getTotalAmount()).append(" PLN\n");
        invoice.append("=========================================\n");
        return invoice.toString();
    }

    public void printInvoice(Order order) {
        System.out.println(generate(order));
    }
}
