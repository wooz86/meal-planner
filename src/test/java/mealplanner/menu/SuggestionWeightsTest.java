package mealplanner.menu;

import mealplanner.recipes.Recipe;
import mealplanner.recipes.Tags;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.random.RandomGeneratorFactory;
import java.util.stream.IntStream;

import static mealplanner.menu.Fixtures.LONG_MENU;
import static mealplanner.menu.Fixtures.TWO_TWO_THREE;
import static mealplanner.menu.Fixtures.childStew;
import static mealplanner.menu.Fixtures.recipe;
import static mealplanner.recipes.Category.CHICKEN;
import static mealplanner.recipes.Category.FISH;
import static mealplanner.recipes.Category.MEAT;
import static mealplanner.recipes.Category.VEGETARIAN;
import static org.assertj.core.api.Assertions.assertThat;

class SuggestionWeightsTest {

    static final int RUNS = 2000;
    static final LocalDate FRIDAY = LocalDate.of(2026, 12, 18);
    static final LocalDate SATURDAY = LocalDate.of(2026, 12, 19);
    static final LocalDate SUNDAY = LocalDate.of(2026, 12, 20);
    static final Recipe FISH_STEW = childStew("Fiskgratäng", FISH);

    static WeeklyMenu propose(long seed, List<Recipe> library) {
        return new MenuPlanner(RandomGeneratorFactory.of("L64X128MixRandom").create(seed)).propose(
                new PlanningInput(TWO_TWO_THREE.menuPeriod(LONG_MENU), library, HouseholdSettings.defaults()));
    }

    /** How often {@code recipe} is proposed for the weekend block Fri 18 – Sun 20 Dec. */
    static double weekendShare(Recipe recipe, List<Recipe> library) {
        long hits = IntStream.range(0, RUNS)
                .filter(seed -> propose(seed, library).batchOn(FRIDAY).map(Batch::recipe).filter(recipe::equals).isPresent())
                .count();
        return (double) hits / RUNS;
    }

    @Test
    void a_child_favourite_is_three_times_as_likely_as_another_child_friendly_recipe() {
        var favourite = childStew("Pannkakor i ugn", VEGETARIAN, Tags.CHILD_FAVOURITE);
        var library = List.of(FISH_STEW, favourite, childStew("Köttfärssås", MEAT), childStew("Kycklinggryta", CHICKEN),
                childStew("Linsgryta", VEGETARIAN));

        // Weights 3, 1, 1, 1: the favourite should be chosen half of the time.
        assertThat(weekendShare(favourite, library)).isBetween(0.45, 0.55);
    }

    @Test
    void weekend_food_is_more_likely_in_a_weekend_block_and_weights_add_up() {
        var stroganoff = childStew("Biff Stroganoff", MEAT, Tags.WEEKEND_FOOD);
        var favouriteWeekend = childStew("Enchiladas", MEAT, Tags.WEEKEND_FOOD, Tags.CHILD_FAVOURITE);
        var library = List.of(FISH_STEW, stroganoff, favouriteWeekend, childStew("Kycklinggryta", CHICKEN),
                childStew("Linsgryta", VEGETARIAN));

        // Weights 3, 3 + 3 = 6, 1, 1 out of 11.
        assertThat(weekendShare(stroganoff, library)).isBetween(0.24, 0.31);
        assertThat(weekendShare(favouriteWeekend, library)).isBetween(0.50, 0.59);
    }

    @Test
    void taco_is_more_likely_in_a_weekend_block_that_starts_on_a_friday() {
        var taco = recipe("Tacos", MEAT, Tags.CHILD_FRIENDLY, Tags.TACO);
        var library = List.of(FISH_STEW, taco, childStew("Kycklinggryta", CHICKEN), childStew("Linsgryta", VEGETARIAN),
                childStew("Köttfärssås", MEAT));

        assertThat(weekendShare(taco, library)).isBetween(0.45, 0.55);
    }

    @Test
    void a_taco_friday_covers_only_friday_and_the_rest_of_the_weekend_becomes_leftovers_days() {
        var taco = recipe("Tacos", MEAT, Tags.CHILD_FRIENDLY, Tags.TACO);

        var menu = propose(1, List.of(FISH_STEW, taco));

        assertThat(menu.batchOn(FRIDAY).orElseThrow().recipe()).isEqualTo(taco);
        assertThat(menu.batchOn(FRIDAY).orElseThrow().days()).containsExactly(FRIDAY);
        assertThat(menu.day(SATURDAY).decision()).isEqualTo(DayDecision.LEFTOVERS_DAY);
        assertThat(menu.day(SUNDAY).decision()).isEqualTo(DayDecision.LEFTOVERS_DAY);
    }

    @Test
    void weights_do_not_apply_on_child_free_days() {
        var favourite = Fixtures.lightStew("Kycklingsallad", CHICKEN, Tags.CHILD_FAVOURITE, Tags.WEEKEND_FOOD);
        var library = List.of(FISH_STEW, childStew("Köttfärssås", MEAT), favourite, Fixtures.lightStew("Linssoppa", VEGETARIAN));
        // Sunday 13 Dec is a single child-free day; two light recipes compete for it.
        LocalDate sunday13 = LocalDate.of(2026, 12, 13);

        long hits = IntStream.range(0, RUNS)
                .filter(seed -> propose(seed, library).batchOn(sunday13).map(Batch::recipe).filter(favourite::equals).isPresent())
                .count();

        assertThat((double) hits / RUNS).isBetween(0.45, 0.55);
    }
}
