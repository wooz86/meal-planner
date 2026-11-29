package mealplanner.menu;

/** Day decision (dagbeslut): what applies to dinner on a menu day. */
public enum DayDecision {
    /** A recipe is eaten, from a batch cooked on this day or earlier. */
    RECIPE,
    /** Leftovers day (Restdag): eat what is already in the fridge and freezer. */
    LEFTOVERS_DAY,
    /** No dinner (Ingen middag) is needed at home. */
    NO_DINNER
}
