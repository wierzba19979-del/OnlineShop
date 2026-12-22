package exception;

/** Invalid product configuration or option list (unknown group, missing choice, unreadable options file). */
public class ConfigurationException extends ShopException {
    public ConfigurationException(String message) {
        super(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
