package model;

import exception.InvalidCustomerDataException;

import java.util.regex.Pattern;

/**
 * Person who places an order. Immutable and always valid: the data is checked and trimmed on creation.
 *
 * @param fullName        full name, must not be blank
 * @param email           e-mail address in the form {@code name@domain.tld}
 * @param shippingAddress delivery address, must not be blank
 */
public record Customer(String fullName, String email, String shippingAddress) {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** @throws InvalidCustomerDataException if any field is blank or the e-mail is malformed */
    public Customer {
        fullName = requireText(fullName, "Full name");
        email = requireText(email, "Email");
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw InvalidCustomerDataException.invalidEmail(email);
        }
        shippingAddress = requireText(shippingAddress, "Shipping address");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw InvalidCustomerDataException.emptyField(fieldName);
        }
        return value.trim();
    }
}