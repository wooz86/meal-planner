package mealplanner.menu;

import mealplanner.recipes.Recipe;

import java.time.LocalDate;
import java.util.List;

/**
 * Batch (sats): one cooking of a recipe, in an amount that covers one or more menu days. It is cooked on its
 * first day, the cooking day (tillagningsdag).
 */
public record Batch(Recipe recipe, List<LocalDate> days) {

    public Batch {
        days = List.copyOf(days);
        if (days.isEmpty()) {
            throw new IllegalArgumentException("a batch covers at least one day");
        }
    }

    public LocalDate cookingDay() {
        return days.getFirst();
    }
}
