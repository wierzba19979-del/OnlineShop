package exception;

/** Customer data is empty or malformed. Created through the factory methods. */
public class InvalidCustomerDataException extends ShopException {
    private static final String EMPTY_FIELD_MESSAGE = "%s cannot be empty.";
    private static final String INVALID_EMAIL_MESSAGE = "Email address is not valid: %s";

    private InvalidCustomerDataException(String message) {
        super(message);
    }

    public static InvalidCustomerDataException emptyField(String fieldName) {
        return new InvalidCustomerDataException(String.format(EMPTY_FIELD_MESSAGE, fieldName));
    }

    public static InvalidCustomerDataException invalidEmail(String email) {
        return new InvalidCustomerDataException(String.format(INVALID_EMAIL_MESSAGE, email));
    }
}
