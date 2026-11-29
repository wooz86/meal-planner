package mealplanner.menu;

import mealplanner.recipes.Recipe;
import mealplanner.schedule.MenuPeriod;

import java.util.List;

/** Everything the menu planner needs to propose a weekly menu. */
public record PlanningInput(MenuPeriod period, List<Recipe> library, HouseholdSettings settings) {

    public PlanningInput {
        library = List.copyOf(library);
    }
}
