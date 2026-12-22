package exception;

/** The order cannot be placed or processed (no cart items, wrong status, missing order). Created through the factory methods. */
public class OrderProcessingException extends ShopException {
    private static final String NULL_ORDER_MESSAGE = "Order cannot be null.";
    private static final String EMPTY_CART_MESSAGE = "Cannot place order: shopping cart is empty.";
    private static final String EMPTY_ORDER_MESSAGE = "Cannot process an empty order.";
    private static final String INVALID_STATUS_MESSAGE = "Order #%d has already been processed or cancelled.";

    private OrderProcessingException(String message) {
        super(message);
    }

    public static OrderProcessingException nullOrder() {
        return new OrderProcessingException(NULL_ORDER_MESSAGE);
    }

    public static OrderProcessingException emptyCart() {
        return new OrderProcessingException(EMPTY_CART_MESSAGE);
    }

    public static OrderProcessingException emptyOrder() {
        return new OrderProcessingException(EMPTY_ORDER_MESSAGE);
    }

    public static OrderProcessingException invalidStatus(long orderId) {
        return new OrderProcessingException(String.format(INVALID_STATUS_MESSAGE, orderId));
    }
}
