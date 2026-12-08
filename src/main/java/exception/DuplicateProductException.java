package exception;

public class DuplicateProductException extends RuntimeException {
    private static final String BY_ID_MESSAGE = "Product with ID %d already exists in the shop.";

    public DuplicateProductException(long productId) {
        super(String.format(BY_ID_MESSAGE, productId));
    }
}
