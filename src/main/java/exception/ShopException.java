package exception;

/** Base class of all errors the shop reports on purpose. The console UI catches it to print a friendly message. */
public class ShopException extends RuntimeException {
    public ShopException(String message) { super(message); }
    public ShopException(String message, Throwable cause) { super(message, cause); }
}

