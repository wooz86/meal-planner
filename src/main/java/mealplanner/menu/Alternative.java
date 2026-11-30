package mealplanner.menu;

import mealplanner.recipes.Recipe;

/** A recipe that could replace the recipe on a menu day, and whether it is under cooldown (karens). */
public record Alternative(Recipe recipe, boolean onCooldown) {
}
