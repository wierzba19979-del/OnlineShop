package exception;

/** Quantity is zero or negative. */
public class InvalidQuantityException extends ShopException {
    private static final String DEFAULT_MESSAGE = "Quantity must be greater than zero.";
    private static final String PROVIDED_MESSAGE = "Invalid quantity: %d. Quantity must be greater than zero.";

    public InvalidQuantityException() {
        super(DEFAULT_MESSAGE);
    }

    public InvalidQuantityException(int quantity) {
        super(String.format(PROVIDED_MESSAGE, quantity));
    }
}
