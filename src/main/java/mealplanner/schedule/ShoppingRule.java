package mealplanner.schedule;

import java.time.DayOfWeek;
import java.util.Objects;

/**
 * Shopping rule (inköpsregel): the preferred weekday for the big shop, and the fallback used when the
 * preferred day is a child day. Under 2-2-3 that is Sunday, else the Monday after.
 */
public record ShoppingRule(DayOfWeek preferred, DayOfWeek fallback) {
    public ShoppingRule {
        Objects.requireNonNull(preferred, "preferred");
        Objects.requireNonNull(fallback, "fallback");
        if (preferred == fallback) {
            throw new IllegalArgumentException("the fallback day must differ from the preferred day");
        }
    }
}
