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
 * <p>Suggestion weights make child favourites more likely on child days, and weekend food and (on a weekend
 * block starting on a Friday) taco more likely in a weekend block. A taco Friday covers only the Friday; the
 * rest of that block becomes Leftovers days, so taco does not need to keep. The same happens when no
 * child-friendly recipe that keeps fits a block: one that doesn't keep is cooked for the first day.
 *
 * <p>Category targets narrow the candidates. When nothing fits, constraints are relaxed in this order:
 * category targets first, then the cooldown (karens) on recipes from the previous accepted menu. Child-friendly,
 * light and preschool-lunch avoidance are never relaxed.
 */
public final class MenuPlanner {

    private final RandomGenerator random;

    public MenuPlanner(RandomGenerator random) {
        this.random = random;
    }

    public WeeklyMenu propose(PlanningInput input) {
        var proposal = new Proposal(input);
        List<List<ScheduleDay>> runs = runs(input.period().days());
        List<ScheduleDay> fishRun = preschoolGivesFish(input) ? null : fishRun(runs);

        for (List<ScheduleDay> run : runs) {
            DayType type = run.getFirst().dayType();
            List<LocalDate> dates = run.stream().map(ScheduleDay::date).toList();
            UnaryOperator<List<Recipe>> categoryTarget = type == DayType.CHILD_DAY
                    ? (run == fishRun ? only(Category.FISH) : UnaryOperator.identity())
                    : proposal::childFreeTargets;
            Set<Category> avoid = java.util.EnumSet.noneOf(Category.class);
            if (type == DayType.CHILD_DAY) {
                avoid.addAll(preschoolLunchOn(input, dates));
                if (run != fishRun) {
                    avoid.add(Category.FISH); // exactly one fish: never in another block, and none when preschool gives it
                }
            }
            proposal.cook(new Run(dates, type), categoryTarget, avoid);
        }
        return proposal.menu();
    }

    /** Recipes that fit the day's day type and are not already in the menu, flagged when under cooldown. */
    public List<Alternative> alternatives(WeeklyMenu menu, LocalDate date, PlanningInput input) {
        DayType type = menu.day(date).dayType();
        String required = type == DayType.CHILD_DAY ? Tags.CHILD_FRIENDLY : Tags.LIGHT;
        var inMenu = menu.batches().stream().map(Batch::recipe).collect(java.util.stream.Collectors.toSet());
        return input.library().stream()
                .filter(Recipe::isMainCourse)
                .filter(r -> r.has(required))
                .filter(r -> !inMenu.contains(r))
                .map(r -> new Alternative(r, input.cooldown().contains(r.id())))
                .toList();
    }

    /**
     * Swaps the recipe on one day for a randomly chosen alternative, avoiding recipes under cooldown unless
     * nothing else fits. The day leaves its batch; the rest of the menu is unchanged.
     */
    public WeeklyMenu swap(WeeklyMenu menu, LocalDate date, PlanningInput input) {
        var alternatives = alternatives(menu, date, input);
        var run = new Run(List.of(date), menu.day(date).dayType());
        var proposal = new Proposal(input);
        Optional<Recipe> chosen = proposal.pick(alternatives.stream().filter(a -> !a.onCooldown()).map(Alternative::recipe).toList(), run)
                .or(() -> proposal.pick(alternatives.stream().map(Alternative::recipe).toList(), run));
        if (chosen.isEmpty()) {
            return menu;
        }
        var swapped = menu.withRecipe(date, chosen.get());
        if (input.cooldown().contains(chosen.get().id())) {
            swapped = swapped.withMarkers(date, Set.of(Marker.REPEATED_FROM_LAST_WEEK));
        }
        return swapped;
    }

    /** Consecutive days of one day type. */
    private record Run(List<LocalDate> dates, DayType type) {
        boolean isWeekendBlock() {
            return type == DayType.CHILD_DAY && dates.stream()
                    .anyMatch(d -> d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY);
        }

        boolean isTacoFridayCandidate() {
            return isWeekendBlock() && dates.getFirst().getDayOfWeek() == DayOfWeek.FRIDAY;
        }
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

    /** The proposal (förslag) being built. */
    private final class Proposal {
        private final PlanningInput input;
        private final List<MenuDay> days = new ArrayList<>();
        private final List<Batch> batches = new ArrayList<>();
        private final Set<Recipe> used = new HashSet<>();
        private final Map<Category, Integer> childFreeCounts = new EnumMap<>(Category.class);
        private final Set<Batch> repeated = new HashSet<>();

        Proposal(PlanningInput input) {
            this.input = input;
        }

        void cook(Run run, UnaryOperator<List<Recipe>> categoryTarget, Set<Category> avoid) {
            DayType type = run.type();
            int eaters = type == DayType.CHILD_DAY ? input.settings().childDayEaters() : input.settings().childFreeEaters();
            List<Batch> cooked = batchesFor(run, categoryTarget, avoid);
            batches.addAll(cooked);
            // A child-day block is cooked once: a batch that covers only its first day leaves Leftovers days after it.
            boolean firstDayOnly = type == DayType.CHILD_DAY && cooked.size() == 1 && cooked.getFirst().days().size() < run.dates().size();
            for (LocalDate date : run.dates()) {
                boolean planned = cooked.stream().anyMatch(b -> b.days().contains(date));
                if (planned) {
                    boolean repeat = cooked.stream().anyMatch(b -> b.days().contains(date) && repeated.contains(b));
                    days.add(new MenuDay(date, type, DayDecision.RECIPE, eaters, repeat ? Set.of(Marker.REPEATED_FROM_LAST_WEEK) : Set.of()));
                } else if (firstDayOnly) {
                    days.add(new MenuDay(date, type, DayDecision.LEFTOVERS_DAY, eaters, Set.of()));
                } else {
                    days.add(new MenuDay(date, type, DayDecision.RECIPE, eaters, Set.of(Marker.NO_SUGGESTION)));
                }
            }
        }

        /**
         * One batch for the whole run if a recipe that keeps fits, otherwise one-day batches. The category target
         * is tried first and given up before giving up on cooking once for the run.
         */
        private List<Batch> batchesFor(Run run, UnaryOperator<List<Recipe>> categoryTarget, Set<Category> avoid) {
            List<LocalDate> dates = run.dates();
            DayType type = run.type();
            if (dates.size() > 1) {
                var keeping = new ArrayList<>(candidates(type, true, avoid));
                if (run.isTacoFridayCandidate()) {
                    candidates(type, false, avoid).stream().filter(r -> r.has(Tags.TACO) && !keeping.contains(r)).forEach(keeping::add);
                }
                Optional<Recipe> recipe = choose(keeping, categoryTarget, run);
                if (recipe.isPresent()) {
                    boolean tacoFriday = run.isTacoFridayCandidate() && recipe.get().has(Tags.TACO);
                    return List.of(use(recipe.get(), tacoFriday ? List.of(dates.getFirst()) : dates, type));
                }
                if (type == DayType.CHILD_DAY) {
                    // Nothing that keeps fits: cook once anyway, for the first day only.
                    return choose(candidates(type, false, avoid), categoryTarget, run)
                            .map(r -> List.of(use(r, List.of(dates.getFirst()), type)))
                            .orElse(List.of());
                }
            }
            var result = new ArrayList<Batch>();
            for (LocalDate date : dates) {
                var any = candidates(type, false, avoid);
                choose(any, categoryTarget, run).ifPresent(recipe -> result.add(use(recipe, List.of(date), type)));
            }
            return result;
        }

        /** Picks from the pool, giving up first the category target and then the cooldown when nothing fits. */
        private Optional<Recipe> choose(List<Recipe> pool, UnaryOperator<List<Recipe>> categoryTarget, Run run) {
            var fresh = pool.stream().filter(r -> !input.cooldown().contains(r.id())).toList();
            return pick(categoryTarget.apply(fresh), run)
                    .or(() -> pick(fresh, run))
                    .or(() -> pick(categoryTarget.apply(pool), run))
                    .or(() -> pick(pool, run));
        }

        /** Weighted random choice: the weights of a recipe's applicable tags add up; no applicable tag means 1. */
        private Optional<Recipe> pick(List<Recipe> candidates, Run run) {
            if (candidates.isEmpty()) {
                return Optional.empty();
            }
            double[] weights = candidates.stream().mapToDouble(r -> weight(r, run)).toArray();
            double total = java.util.Arrays.stream(weights).sum();
            double point = random.nextDouble(total);
            for (int i = 0; i < candidates.size(); i++) {
                point -= weights[i];
                if (point < 0) {
                    return Optional.of(candidates.get(i));
                }
            }
            return Optional.of(candidates.getLast());
        }

        private double weight(Recipe recipe, Run run) {
            if (run.type() != DayType.CHILD_DAY) {
                return 1;
            }
            var w = input.settings().weights();
            double sum = 0;
            if (recipe.has(Tags.CHILD_FAVOURITE)) {
                sum += w.childFavourite();
            }
            if (run.isWeekendBlock() && recipe.has(Tags.WEEKEND_FOOD)) {
                sum += w.weekendFood();
            }
            if (run.isTacoFridayCandidate() && recipe.has(Tags.TACO)) {
                sum += w.taco();
            }
            return sum == 0 ? 1 : sum;
        }

        private Batch use(Recipe recipe, List<LocalDate> dates, DayType type) {
            used.add(recipe);
            if (type == DayType.CHILD_FREE && recipe.category() != null) {
                childFreeCounts.merge(recipe.category(), 1, Integer::sum);
            }
            var batch = new Batch(recipe, dates);
            if (input.cooldown().contains(recipe.id())) {
                repeated.add(batch);
            }
            return batch;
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
