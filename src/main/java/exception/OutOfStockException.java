package exception;

/** Not enough pieces of a product in stock. */
public class OutOfStockException extends ShopException {
    private static final String DEFAULT_MESSAGE = "Product is out of stock.";
    private static final String DETAILS_MESSAGE = "Insufficient stock for product '%s' (available: %d, requested: %d).";

    public OutOfStockException() {
        super(DEFAULT_MESSAGE);
    }

    public OutOfStockException(String productName, int availableQuantity, int requestedQuantity) {
        super(String.format(DETAILS_MESSAGE, productName, availableQuantity, requestedQuantity));
    }
}
