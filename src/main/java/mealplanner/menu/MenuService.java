package mealplanner.menu;

import mealplanner.recipes.RecipeRepository;
import mealplanner.schedule.NoScheduleException;
import mealplanner.schedule.ScheduleRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.random.RandomGenerator;

/** Application layer for weekly menus: gathers the planner's input, and stores what it proposes. */
@Service
public class MenuService {

    private final ScheduleRepository schedules;
    private final RecipeRepository recipes;
    private final MenuRepository menus;
    private final RandomGenerator random;

    MenuService(ScheduleRepository schedules, RecipeRepository recipes, MenuRepository menus, RandomGenerator random) {
        this.schedules = schedules;
        this.recipes = recipes;
        this.menus = menus;
        this.random = random;
    }

    /** Proposes a weekly menu for the period that {@code date} belongs to. */
    public StoredMenu propose(LocalDate date) {
        var schedule = schedules.load().orElseThrow(NoScheduleException::new);
        var input = new PlanningInput(schedule.menuPeriod(date), recipes.findAll(), HouseholdSettings.defaults());
        return menus.saveProposal(new MenuPlanner(random).propose(input));
    }
}
