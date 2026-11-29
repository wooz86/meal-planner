package mealplanner.menu;

/**
 * Suggestion weights (förslagsvikter): how many times more likely a recipe with a tag is to be proposed.
 * Weights of several applicable tags add up; a recipe with none of them has weight 1.
 *
 * @param childFavourite applies on child days
 * @param weekendFood    applies in a weekend block
 * @param taco           applies in a weekend block that starts on a Friday
 */
public record SuggestionWeights(double childFavourite, double weekendFood, double taco) {

    public static final double DEFAULT = 3;

    public SuggestionWeights {
        if (childFavourite < 1 || weekendFood < 1 || taco < 1) {
            throw new IllegalArgumentException("a suggestion weight is at least 1");
        }
    }

    public static SuggestionWeights defaults() {
        return new SuggestionWeights(DEFAULT, DEFAULT, DEFAULT);
    }
}
