package mealplanner.menu;

import mealplanner.menu.MenuDay.Marker;
import mealplanner.recipes.Recipe;
import mealplanner.recipes.Tags;
import mealplanner.schedule.DayType;
import mealplanner.schedule.ScheduleDay;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * Proposes a weekly menu (förslag). Pure apart from the injected random source.
 *
 * <p>Consecutive days of the same day type form a run. A run of child days (a child-day block) is cooked as
 * one batch of a child-friendly recipe that keeps; a run of child-free days gets as few batches of a light
 * recipe that keeps as possible. A recipe appears at most once per menu.
 */
public final class MenuPlanner {

    private final RandomGenerator random;

    public MenuPlanner(RandomGenerator random) {
        this.random = random;
    }

    public WeeklyMenu propose(PlanningInput input) {
        var days = new ArrayList<MenuDay>();
        var batches = new ArrayList<Batch>();
        Set<Recipe> used = new HashSet<>();

        for (List<ScheduleDay> run : runs(input.period().days())) {
            DayType type = run.getFirst().dayType();
            int eaters = type == DayType.CHILD_DAY ? input.settings().childDayEaters() : input.settings().childFreeEaters();
            List<LocalDate> dates = run.stream().map(ScheduleDay::date).toList();

            for (Batch batch : batchesFor(dates, type, input.library(), used)) {
                batches.add(batch);
            }
            for (LocalDate date : dates) {
                boolean planned = batches.stream().anyMatch(b -> b.days().contains(date));
                days.add(new MenuDay(date, type, DayDecision.RECIPE, eaters, planned ? Set.of() : Set.of(Marker.NO_SUGGESTION)));
            }
        }
        return new WeeklyMenu(input.period().start(), input.period().end(), days, batches);
    }

    /** One batch for the whole run if a recipe that keeps fits, otherwise one-day batches. */
    private List<Batch> batchesFor(List<LocalDate> dates, DayType type, List<Recipe> library, Set<Recipe> used) {
        if (dates.size() > 1) {
            Optional<Recipe> keeping = pick(candidates(type, library, used, true));
            if (keeping.isPresent()) {
                used.add(keeping.get());
                return List.of(new Batch(keeping.get(), dates));
            }
        }
        var batches = new ArrayList<Batch>();
        for (LocalDate date : dates) {
            pick(candidates(type, library, used, false)).ifPresent(recipe -> {
                used.add(recipe);
                batches.add(new Batch(recipe, List.of(date)));
            });
        }
        return batches;
    }

    private static List<Recipe> candidates(DayType type, List<Recipe> library, Set<Recipe> used, boolean mustKeep) {
        String required = type == DayType.CHILD_DAY ? Tags.CHILD_FRIENDLY : Tags.LIGHT;
        return library.stream()
                .filter(Recipe::isMainCourse)
                .filter(r -> r.has(required))
                .filter(r -> !mustKeep || r.has(Tags.KEEPS))
                .filter(r -> !used.contains(r))
                .toList();
    }

    private Optional<Recipe> pick(List<Recipe> candidates) {
        return candidates.isEmpty() ? Optional.empty() : Optional.of(candidates.get(random.nextInt(candidates.size())));
    }

    /** Splits the period into runs of consecutive days with the same day type. */
    private static List<List<ScheduleDay>> runs(List<ScheduleDay> days) {
        var runs = new ArrayList<List<ScheduleDay>>();
        for (ScheduleDay day : days) {
            if (runs.isEmpty() || runs.getLast().getFirst().dayType() != day.dayType()) {
                runs.add(new ArrayList<>());
            }
            runs.getLast().add(day);
        }
        return runs;
    }
}
