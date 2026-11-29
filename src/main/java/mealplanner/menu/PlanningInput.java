package mealplanner.menu;

import mealplanner.recipes.Recipe;
import mealplanner.schedule.MenuPeriod;

import java.util.List;
import java.util.Set;

/**
 * Everything the menu planner needs to propose a weekly menu.
 *
 * @param cooldown ids of the recipes in the previous accepted weekly menu, as it was when its period ended
 */
public record PlanningInput(MenuPeriod period, List<Recipe> library, HouseholdSettings settings, PreschoolLunch preschoolLunch,
                            Set<Long> cooldown) {

    public PlanningInput {
        library = List.copyOf(library);
        preschoolLunch = preschoolLunch == null ? PreschoolLunch.none() : preschoolLunch;
        cooldown = cooldown == null ? Set.of() : Set.copyOf(cooldown);
    }

    public PlanningInput(MenuPeriod period, List<Recipe> library, HouseholdSettings settings) {
        this(period, library, settings, PreschoolLunch.none(), Set.of());
    }
}
