package mealplanner.menu;

import mealplanner.recipes.Recipe;
import mealplanner.schedule.MenuPeriod;

import java.util.List;

/** Everything the menu planner needs to propose a weekly menu. */
public record PlanningInput(MenuPeriod period, List<Recipe> library, HouseholdSettings settings, PreschoolLunch preschoolLunch) {

    public PlanningInput {
        library = List.copyOf(library);
        preschoolLunch = preschoolLunch == null ? PreschoolLunch.none() : preschoolLunch;
    }

    public PlanningInput(MenuPeriod period, List<Recipe> library, HouseholdSettings settings) {
        this(period, library, settings, PreschoolLunch.none());
    }
}
