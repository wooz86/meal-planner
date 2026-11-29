package mealplanner.recipes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * A recipe (recept). Only main courses have a category and can be chosen for a weekly menu.
 *
 * @param servings          serving count (portionsantal): how many people the recipe feeds as written
 * @param servingsDefaulted true when the serving count was not given and the default of 4 was used
 */
public record Recipe(
        long id,
        String name,
        Category category,
        int servings,
        boolean servingsDefaulted,
        Integer totalTimeMin,
        Set<String> tags,
        List<Ingredient> ingredients,
        String instructions) {

    public static final int DEFAULT_SERVINGS = 4;

    public Recipe {
        tags = Set.copyOf(tags);
        ingredients = List.copyOf(ingredients);
    }

    public boolean has(String tag) {
        return tags.contains(tag);
    }

    public boolean isMainCourse() {
        return has(Tags.MAIN_COURSE);
    }

    /** A line of a recipe: an item with quantity, unit and an optional note such as "hackad". */
    public record Ingredient(String item, BigDecimal quantity, String unit, String note) {
    }
}
