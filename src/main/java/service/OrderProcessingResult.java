package service;

import model.Order;

/** Outcome of processing one order: {@code error} is {@code null} when the order was processed successfully. */
public record OrderProcessingResult(Order order, Throwable error) {

    public boolean isSuccess() {
        return error == null;
    }
}
