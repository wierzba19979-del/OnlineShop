package model;

import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.List;

/** A smartphone. The customer chooses a color and a battery, and any number of accessories. */
@SuperBuilder
@ToString(callSuper = true)
public class Smartphone extends Product {
    public static final OptionGroup COLOR = new OptionGroup("Color", false);
    public static final OptionGroup BATTERY = new OptionGroup("Battery", false);
    public static final OptionGroup ACCESSORIES = new OptionGroup("Accessories", true);

    @Override
    public List<OptionGroup> getOptionGroups() {
        return List.of(COLOR, BATTERY, ACCESSORIES);
    }
}
