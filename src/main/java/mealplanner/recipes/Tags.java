package mealplanner.recipes;

/**
 * Tags with a meaning in the domain. Any other string is a free tag, such as "taco" or "pasta".
 * See CONTEXT.md for definitions.
 */
public final class Tags {
    /** Main course: can be chosen for a weekly menu. */
    public static final String MAIN_COURSE = "main-course";
    /** Child-friendly: the children eat it. */
    public static final String CHILD_FRIENDLY = "child-friendly";
    /** Child favourite: the children ask for it. */
    public static final String CHILD_FAVOURITE = "child-favourite";
    /** Light: low-calorie food for child-free days. */
    public static final String LIGHT = "light";
    /** Keeps: still good the next day, so it can cover several days. */
    public static final String KEEPS = "keeps";
    /** Weekend food: a bit nicer, for a weekend with the children. */
    public static final String WEEKEND_FOOD = "weekend-food";
    /** Emergency meal: can always be cooked from what is normally at home. */
    public static final String EMERGENCY_MEAL = "emergency-meal";
    /** Free tag with a special rule on Fridays. */
    public static final String TACO = "taco";

    private Tags() {
    }
}
