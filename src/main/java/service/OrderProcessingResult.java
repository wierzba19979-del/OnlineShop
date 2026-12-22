package service;

import model.Order;

/**
 * Outcome of processing one order: {@code error} is {@code null} when the order was processed successfully.
 *
 * @param order the order that was processed
 * @param error why processing failed, or {@code null} on success
 */
public record OrderProcessingResult(Order order, Throwable error) {

    /** @return {@code true} if the order was processed */
    public boolean isSuccess() {
        return error == null;
    }
}
