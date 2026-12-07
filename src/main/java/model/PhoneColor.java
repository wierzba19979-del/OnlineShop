package model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum PhoneColor {
    BLACK("Midnight Black"),
    SILVER("Starlight Silver"),
    BLUE("Pacific Blue"),
    GOLD("Desert Gold");

    private final String displayName;
}
