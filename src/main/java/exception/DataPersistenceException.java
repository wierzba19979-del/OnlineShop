package exception;

/** Reading or writing the orders file failed. */
public class DataPersistenceException extends ShopException {
    private static final String SAVE_ERROR_MESSAGE = "Failed to save order #%d to file.";
    private static final String READ_ERROR_MESSAGE = "Failed to read orders from file.";

    public DataPersistenceException(long orderId, Throwable cause) {
        super(String.format(SAVE_ERROR_MESSAGE, orderId), cause);
    }

    public DataPersistenceException(Throwable cause) {
        super(READ_ERROR_MESSAGE, cause);
    }
}
