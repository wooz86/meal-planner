package mealplanner.menu;

import mealplanner.menu.MenuDay.Marker;
import mealplanner.recipes.Category;
import mealplanner.recipes.Recipe;
import mealplanner.recipes.Tags;
import mealplanner.schedule.DayType;
import mealplanner.schedule.ScheduleDay;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.random.RandomGenerator;

/**
 * Proposes a weekly menu (förslag). Pure apart from the injected random source.
 *
 * <p>Consecutive days of the same day type form a run. A run of child days (a child-day block) is cooked as
 * one batch of a child-friendly recipe that keeps; a run of child-free days gets as few batches of a light
 * recipe that keeps as possible. A recipe appears at most once per menu.
 *
 * <p>The children get exactly one fish per menu, and preschool fish on the menu's child days counts. A child
 * batch never has the preschool lunch category of any day in its block.
 *
 * <p>Category targets narrow the candidates. When nothing fits, constraints are relaxed in this order:
 * category targets first. Child-friendly, light and preschool-lunch avoidance are never relaxed.
 */
public final class MenuPlanner {

    private final RandomGenerator random;

    public MenuPlanner(RandomGenerator random) {
        this.random = random;
    }

    public WeeklyMenu propose(PlanningInput input) {
        var plan = new Plan(input);
        List<List<ScheduleDay>> runs = runs(input.period().days());
        List<ScheduleDay> fishRun = preschoolGivesFish(input) ? null : fishRun(runs);

        for (List<ScheduleDay> run : runs) {
            DayType type = run.getFirst().dayType();
            List<LocalDate> dates = run.stream().map(ScheduleDay::date).toList();
            UnaryOperator<List<Recipe>> categoryTarget = type == DayType.CHILD_DAY
                    ? (run == fishRun ? only(Category.FISH) : except(Category.FISH))
                    : plan::childFreeTargets;
            Set<Category> avoid = type == DayType.CHILD_DAY ? preschoolLunchOn(input, dates) : Set.of();
            plan.cook(dates, type, categoryTarget, avoid);
        }
        return plan.menu();
    }

    private static boolean preschoolGivesFish(PlanningInput input) {
        return input.period().days().stream()
                .filter(d -> d.dayType() == DayType.CHILD_DAY)
                .anyMatch(d -> input.preschoolLunch().on(d.date()).orElse(null) == Category.FISH);
    }

    private static Set<Category> preschoolLunchOn(PlanningInput input, List<LocalDate> dates) {
        var lunches = java.util.EnumSet.noneOf(Category.class);
        dates.forEach(d -> input.preschoolLunch().on(d).ifPresent(lunches::add));
        return lunches;
    }

    /** The child-day block that gets the week's fish: the first weekday block, else the first block. */
    private static List<ScheduleDay> fishRun(List<List<ScheduleDay>> runs) {
        var childRuns = runs.stream().filter(r -> r.getFirst().dayType() == DayType.CHILD_DAY).toList();
        return childRuns.stream().filter(r -> !isWeekend(r)).findFirst().orElse(childRuns.isEmpty() ? null : childRuns.getFirst());
    }

    private static boolean isWeekend(List<ScheduleDay> run) {
        return run.stream().anyMatch(d -> d.date().getDayOfWeek() == DayOfWeek.SATURDAY || d.date().getDayOfWeek() == DayOfWeek.SUNDAY);
    }

    private static UnaryOperator<List<Recipe>> only(Category category) {
        return recipes -> recipes.stream().filter(r -> r.category() == category).toList();
    }

    private static UnaryOperator<List<Recipe>> except(Category category) {
        return recipes -> recipes.stream().filter(r -> r.category() != category).toList();
    }

    /** The menu being built. */
    private final class Plan {
        private final PlanningInput input;
        private final List<MenuDay> days = new ArrayList<>();
        private final List<Batch> batches = new ArrayList<>();
        private final Set<Recipe> used = new HashSet<>();
        private final Map<Category, Integer> childFreeCounts = new EnumMap<>(Category.class);

        Plan(PlanningInput input) {
            this.input = input;
        }

        void cook(List<LocalDate> dates, DayType type, UnaryOperator<List<Recipe>> categoryTarget, Set<Category> avoid) {
            int eaters = type == DayType.CHILD_DAY ? input.settings().childDayEaters() : input.settings().childFreeEaters();
            List<Batch> cooked = batchesFor(dates, type, categoryTarget, avoid);
            batches.addAll(cooked);
            for (LocalDate date : dates) {
                boolean planned = cooked.stream().anyMatch(b -> b.days().contains(date));
                days.add(new MenuDay(date, type, DayDecision.RECIPE, eaters, planned ? Set.of() : Set.of(Marker.NO_SUGGESTION)));
            }
        }

        /**
         * One batch for the whole run if a recipe that keeps fits, otherwise one-day batches. The category target
         * is tried first and given up before giving up on cooking once for the run.
         */
        private List<Batch> batchesFor(List<LocalDate> dates, DayType type, UnaryOperator<List<Recipe>> categoryTarget,
                                       Set<Category> avoid) {
            if (dates.size() > 1) {
                var keeping = candidates(type, true, avoid);
                Optional<Recipe> recipe = pick(categoryTarget.apply(keeping)).or(() -> pick(keeping));
                if (recipe.isPresent()) {
                    return List.of(use(recipe.get(), dates, type));
                }
            }
            var result = new ArrayList<Batch>();
            for (LocalDate date : dates) {
                var any = candidates(type, false, avoid);
                pick(categoryTarget.apply(any)).or(() -> pick(any)).ifPresent(recipe -> result.add(use(recipe, List.of(date), type)));
            }
            return result;
        }

        private Batch use(Recipe recipe, List<LocalDate> dates, DayType type) {
            used.add(recipe);
            if (type == DayType.CHILD_FREE && recipe.category() != null) {
                childFreeCounts.merge(recipe.category(), 1, Integer::sum);
            }
            return new Batch(recipe, dates);
        }

        /** Narrows to categories still wanted, and away from categories already at their maximum. */
        List<Recipe> childFreeTargets(List<Recipe> recipes) {
            var targets = input.settings().childFreeTargets();
            var allowed = recipes.stream()
                    .filter(r -> r.category() == null || !targets.getOrDefault(r.category(), new CategoryTarget(null, null))
                            .isFull(childFreeCounts.getOrDefault(r.category(), 0)))
                    .toList();
            var wanted = allowed.stream()
                    .filter(r -> r.category() != null && targets.getOrDefault(r.category(), new CategoryTarget(null, null))
                            .wantsMore(childFreeCounts.getOrDefault(r.category(), 0)))
                    .toList();
            return wanted.isEmpty() ? allowed : wanted;
        }

        private List<Recipe> candidates(DayType type, boolean mustKeep, Set<Category> avoid) {
            String required = type == DayType.CHILD_DAY ? Tags.CHILD_FRIENDLY : Tags.LIGHT;
            return input.library().stream()
                    .filter(Recipe::isMainCourse)
                    .filter(r -> r.has(required))
                    .filter(r -> !mustKeep || r.has(Tags.KEEPS))
                    .filter(r -> !used.contains(r))
                    .filter(r -> r.category() == null || !avoid.contains(r.category()))
                    .toList();
        }

        WeeklyMenu menu() {
            return new WeeklyMenu(input.period().start(), input.period().end(), days, batches);
        }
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
