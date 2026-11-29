package mealplanner.recipes;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;

/** A main course's main protein (kategori). */
public enum Category {
    MEAT("meat"), CHICKEN("chicken"), FISH("fish"), VEGETARIAN("vegetarian");

    private final String code;

    Category(String code) {
        this.code = code;
    }

    @JsonValue
    public String code() {
        return code;
    }

    @JsonCreator
    public static Category fromCode(String code) {
        return Arrays.stream(values())
                .filter(c -> c.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown category: " + code));
    }
}
