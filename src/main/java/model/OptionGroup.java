package model;

/** A kind of choice a product type offers, e.g. "Processor" (pick one) or "Accessories" (pick any number). */
public record OptionGroup(String name, boolean multiple) {

    public OptionGroup {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Option group name cannot be empty.");
        }
    }
}
