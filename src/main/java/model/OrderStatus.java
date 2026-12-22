package model;

/** Stage of an order. Only {@link #NEW} and {@link #PROCESSED} are used by the current flow. */
public enum OrderStatus {
    /** Placed, stock not reserved yet. */
    NEW,
    /** Stock reserved and the order saved. */
    PROCESSED,
    /** Handed over for delivery (reserved for future use). */
    SHIPPED,
    /** Canceled by the customer or the shop (reserved for future use). */
    CANCELED
}
