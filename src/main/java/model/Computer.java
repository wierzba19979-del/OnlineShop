package model;

import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.List;

@SuperBuilder
@ToString(callSuper = true)
public class Computer extends Product {
    public static final OptionGroup PROCESSOR = new OptionGroup("Processor", false);
    public static final OptionGroup RAM = new OptionGroup("RAM", false);

    @Override
    public List<OptionGroup> getOptionGroups() {
        return List.of(PROCESSOR, RAM);
    }
}
