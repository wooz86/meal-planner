package mealplanner.menu;

/**
 * The household's planning settings.
 *
 * @param childDayEaters  default number of eaters on a child day
 * @param childFreeEaters default number of eaters on a child-free day
 */
public record HouseholdSettings(int childDayEaters, int childFreeEaters) {

    public HouseholdSettings {
        if (childDayEaters < 1 || childFreeEaters < 1) {
            throw new IllegalArgumentException("at least one person eats dinner on a planned day");
        }
    }

    public static HouseholdSettings defaults() {
        return new HouseholdSettings(3, 1);
    }
}
