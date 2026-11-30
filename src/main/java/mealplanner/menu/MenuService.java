package mealplanner.menu;

import mealplanner.recipes.RecipeRepository;
import mealplanner.schedule.NoScheduleException;
import mealplanner.schedule.ScheduleRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import mealplanner.schedule.MenuPeriod;
import java.util.random.RandomGenerator;

/** Application layer for weekly menus: gathers the planner's input, and stores what it proposes. */
@Service
public class MenuService {

    private final ScheduleRepository schedules;
    private final RecipeRepository recipes;
    private final MenuRepository menus;
    private final SettingsRepository settings;
    private final RandomGenerator random;
    private final java.time.Clock clock;

    MenuService(ScheduleRepository schedules, RecipeRepository recipes, MenuRepository menus, SettingsRepository settings,
                RandomGenerator random, java.time.Clock clock) {
        this.clock = clock;
        this.schedules = schedules;
        this.recipes = recipes;
        this.menus = menus;
        this.settings = settings;
        this.random = random;
    }

    /** Proposes a weekly menu for the period that {@code date} belongs to. */
    public StoredMenu propose(LocalDate date) {
        var schedule = schedules.load().orElseThrow(NoScheduleException::new);
        return menus.saveProposal(new MenuPlanner(random).propose(planningInput(schedule.menuPeriod(date))));
    }

    /** Recipes that could replace the recipe on a menu day. */
    public Optional<List<Alternative>> alternatives(long menuId, LocalDate date) {
        return menus.find(menuId).map(stored -> new MenuPlanner(random).alternatives(stored.menu(), date, planningInput(stored)));
    }

    /** Swaps the recipe on one day: for the chosen recipe, or a random alternative when none is chosen. */
    public Optional<StoredMenu> swap(long menuId, LocalDate date, Long recipeId) {
        return menus.find(menuId).map(this::stillOpen).map(stored -> {
            WeeklyMenu swapped = recipeId == null
                    ? new MenuPlanner(random).swap(stored.menu(), date, planningInput(stored))
                    : stored.menu().withRecipe(date, recipes.find(recipeId)
                            .orElseThrow(() -> new IllegalArgumentException("no recipe " + recipeId)));
            return menus.update(stored.id(), swapped);
        });
    }

    /**
     * A menu whose period has ended is history: it is what the next menu's cooldown is based on, so it is kept
     * as it was when the period ended.
     */
    private StoredMenu stillOpen(StoredMenu stored) {
        if (stored.menu().end().isBefore(LocalDate.now(clock))) {
            throw new MenuPeriodEndedException();
        }
        return stored;
    }

    private PlanningInput planningInput(StoredMenu stored) {
        var schedule = schedules.load().orElseThrow(NoScheduleException::new);
        return planningInput(schedule.menuPeriod(stored.menu().start()));
    }

    private PlanningInput planningInput(MenuPeriod period) {
        var household = settings.load();
        var lunch = new PreschoolLunch(household.preschoolLunch(), schedules.preschoolFreeDays());
        var cooldown = menus.previousAccepted(period.start())
                .map(previous -> previous.menu().batches().stream().map(b -> b.recipe().id()).collect(Collectors.toSet()))
                .orElse(Set.of());
        return new PlanningInput(period, recipes.findAll(), household, lunch, cooldown);
    }

    public Optional<StoredMenu> accept(long menuId) {
        menus.accept(menuId, MenuRepository.AcceptedHow.MANUAL, clock.instant());
        return menus.find(menuId);
    }

    /** Accepts every proposal that has not been accepted by the day after its shopping day. */
    @org.springframework.scheduling.annotation.Scheduled(cron = "0 5 * * * *", zone = "${mealplanner.time-zone:Europe/Stockholm}")
    public void acceptDueMenus() {
        LocalDate today = LocalDate.now(clock);
        for (long id : menus.proposalsStartedBefore(today)) {
            menus.accept(id, MenuRepository.AcceptedHow.AUTOMATIC, clock.instant());
        }
    }

    /** Changes the day decision and/or the number of eaters of one menu day. */
    public Optional<StoredMenu> adjustDay(long menuId, LocalDate date, DayDecision decision, Integer eaters) {
        return menus.find(menuId).map(this::stillOpen).map(stored -> {
            WeeklyMenu menu = stored.menu();
            if (decision != null && decision != menu.day(date).decision()) {
                menu = menu.withDecision(date, decision);
            }
            if (eaters != null) {
                menu = menu.withEaters(date, eaters);
            }
            return menus.update(stored.id(), menu);
        });
    }
}
