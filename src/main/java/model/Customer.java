package model;

import exception.InvalidCustomerDataException;
import lombok.Getter;
import lombok.ToString;

import java.util.regex.Pattern;

@Getter
@ToString
public class Customer {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String fullName;
    private final String email;
    private final String shippingAddress;

    public Customer(String fullName, String email, String shippingAddress) {
        this.fullName = requireText(fullName, "Full name");
        this.email = requireText(email, "Email");
        if (!EMAIL_PATTERN.matcher(this.email).matches()) {
            throw InvalidCustomerDataException.invalidEmail(this.email);
        }
        this.shippingAddress = requireText(shippingAddress, "Shipping address");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw InvalidCustomerDataException.emptyField(fieldName);
        }
        return value.trim();
    }
}