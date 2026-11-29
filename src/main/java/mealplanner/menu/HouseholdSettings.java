package mealplanner.menu;

import mealplanner.recipes.Category;

import java.time.DayOfWeek;
import java.util.Map;

/**
 * The household's planning settings.
 *
 * @param childDayEaters   default number of eaters on a child day
 * @param childFreeEaters  default number of eaters on a child-free day
 * @param childFreeTargets category targets for the batches on child-free days. For child days the target is
 *                         fixed: exactly one fish per weekly menu.
 * @param preschoolLunch   the preschool's lunch category per weekday; weekdays that vary are left out
 * @param weights          suggestion weights for child favourites, weekend food and taco
 */
public record HouseholdSettings(int childDayEaters, int childFreeEaters, Map<Category, CategoryTarget> childFreeTargets,
                                Map<DayOfWeek, Category> preschoolLunch, SuggestionWeights weights) {

    public HouseholdSettings {
        if (childDayEaters < 1 || childFreeEaters < 1) {
            throw new IllegalArgumentException("at least one person eats dinner on a planned day");
        }
        childFreeTargets = childFreeTargets == null ? Map.of() : Map.copyOf(childFreeTargets);
        preschoolLunch = preschoolLunch == null ? Map.of() : Map.copyOf(preschoolLunch);
        weights = weights == null ? SuggestionWeights.defaults() : weights;
    }

    public static HouseholdSettings defaults() {
        return new HouseholdSettings(3, 1, Map.of(), Map.of(), SuggestionWeights.defaults());
    }

    public HouseholdSettings withChildFreeTargets(Map<Category, CategoryTarget> targets) {
        return new HouseholdSettings(childDayEaters, childFreeEaters, targets, preschoolLunch, weights);
    }
}
