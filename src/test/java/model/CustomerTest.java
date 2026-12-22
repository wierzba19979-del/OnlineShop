package model;

import exception.InvalidCustomerDataException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomerTest {

    @Test
    void validDataCreatesCustomerAndIsTrimmed() {
        Customer customer = new Customer("  Jan Kowalski ", " jan@example.com ", " Main St 1, Warsaw ");

        assertEquals("Jan Kowalski", customer.fullName());
        assertEquals("jan@example.com", customer.email());
        assertEquals("Main St 1, Warsaw", customer.shippingAddress());
    }

    @Test
    void emptyOrMissingNameIsRejected() {
        assertThrows(InvalidCustomerDataException.class, () -> new Customer("", "jan@example.com", "Main St 1"));
        assertThrows(InvalidCustomerDataException.class, () -> new Customer("   ", "jan@example.com", "Main St 1"));
        assertThrows(InvalidCustomerDataException.class, () -> new Customer(null, "jan@example.com", "Main St 1"));
    }

    @Test
    void emptyOrMissingAddressIsRejected() {
        assertThrows(InvalidCustomerDataException.class, () -> new Customer("Jan", "jan@example.com", " "));
        assertThrows(InvalidCustomerDataException.class, () -> new Customer("Jan", "jan@example.com", null));
    }

    @Test
    void emptyOrMissingEmailIsRejected() {
        assertThrows(InvalidCustomerDataException.class, () -> new Customer("Jan", "", "Main St 1"));
        assertThrows(InvalidCustomerDataException.class, () -> new Customer("Jan", null, "Main St 1"));
    }

    @Test
    void malformedEmailIsRejected() {
        String[] invalid = {"jan.example.com", "jan@", "@example.com", "jan@example", "jan @example.com",
                "jan@exa mple.com", "jan@@example.com"};
        for (String email : invalid) {
            assertThrows(InvalidCustomerDataException.class,
                    () -> new Customer("Jan", email, "Main St 1"), email);
        }
    }

    @Test
    void commonEmailFormsAreAccepted() {
        String[] valid = {"jan@example.com", "jan.kowalski+shop@mail.example.pl", "j_k-1@sub.domain.org"};
        for (String email : valid) {
            assertEquals(email, new Customer("Jan", email, "Main St 1").email());
        }
    }

    @Test
    void errorMessageNamesTheInvalidField() {
        InvalidCustomerDataException name = assertThrows(InvalidCustomerDataException.class,
                () -> new Customer("", "jan@example.com", "Main St 1"));
        InvalidCustomerDataException email = assertThrows(InvalidCustomerDataException.class,
                () -> new Customer("Jan", "abc", "Main St 1"));

        assertTrue(name.getMessage().contains("Full name"));
        assertTrue(email.getMessage().contains("Email"));
    }
}
