package mealplanner.recipes;

/**
 * Tags (märkningar) with a meaning in the domain. Any other string is a free tag, such as "taco" or "pasta".
 * See CONTEXT.md for definitions.
 */
public final class Tags {
    /** Huvudrätt: can be chosen for a weekly menu. */
    public static final String MAIN_COURSE = "main-course";
    /** Barnvänlig: the children eat it. */
    public static final String CHILD_FRIENDLY = "child-friendly";
    /** Barnfavorit: the children ask for it. */
    public static final String CHILD_FAVOURITE = "child-favourite";
    /** Lätt: low-calorie food for child-free days. */
    public static final String LIGHT = "light";
    /** Håller: still good the next day, so it can cover several days. */
    public static final String KEEPS = "keeps";
    /** Helgmat: a bit nicer, for a weekend with the children. */
    public static final String WEEKEND_FOOD = "weekend-food";
    /** Nödlösning: can always be cooked from what is normally at home. */
    public static final String EMERGENCY_MEAL = "emergency-meal";
    /** Free tag with a special rule on Fridays. */
    public static final String TACO = "taco";

    private Tags() {
    }
}
