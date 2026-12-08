package exception;

public class ProductNotFoundException extends RuntimeException {
    private static final String DEFAULT_MESSAGE = "Product not found.";
    private static final String BY_ID_MESSAGE = "Product with ID %d not found.";

    public ProductNotFoundException() {
        super(DEFAULT_MESSAGE);
    }

    public ProductNotFoundException(long productId) {
        super(String.format(BY_ID_MESSAGE, productId));
    }
}
