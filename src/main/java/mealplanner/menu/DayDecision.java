package mealplanner.menu;

/** Day decision: what applies to dinner on a menu day. */
public enum DayDecision {
    /** A recipe is eaten, from a batch cooked on this day or earlier. */
    RECIPE,
    /** Leftovers day: eat what is already in the fridge and freezer. */
    LEFTOVERS_DAY,
    /** No dinner is needed at home. */
    NO_DINNER
}
