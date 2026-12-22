package model;

import lombok.ToString;
import lombok.experimental.SuperBuilder;

/** Other electronics (headphones, cables, ...). Has no options to configure. */
@SuperBuilder
@ToString(callSuper = true)
public class Electronics extends Product{
}
