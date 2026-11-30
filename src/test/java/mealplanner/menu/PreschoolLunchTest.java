package mealplanner.menu;

import mealplanner.recipes.Recipe;
import org.junit.jupiter.api.RepeatedTest;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGeneratorFactory;

import static mealplanner.menu.Fixtures.LONG_MENU;
import static mealplanner.menu.Fixtures.SHORT_MENU;
import static mealplanner.menu.Fixtures.TWO_TWO_THREE;
import static mealplanner.menu.Fixtures.childStew;
import static mealplanner.menu.Fixtures.lightStew;
import static mealplanner.recipes.Category.CHICKEN;
import static mealplanner.recipes.Category.FISH;
import static mealplanner.recipes.Category.MEAT;
import static mealplanner.recipes.Category.VEGETARIAN;
import static org.assertj.core.api.Assertions.assertThat;

class PreschoolLunchTest {

    /** Mon vegetarian, Wed fish, Thu vegetarian. Tue and Fri vary, so they have no preschool lunch. */
    static final PreschoolLunch LUNCH = new PreschoolLunch(
            Map.of(DayOfWeek.MONDAY, VEGETARIAN, DayOfWeek.WEDNESDAY, FISH, DayOfWeek.THURSDAY, VEGETARIAN), Set.of());

    static final List<Recipe> LIBRARY = List.of(
            childStew("Fish gratin", FISH), childStew("Salmon lasagne", FISH),
            childStew("Bolognese", MEAT), childStew("Chicken stew", CHICKEN), childStew("Lentil stew", VEGETARIAN),
            lightStew("Lentil soup", VEGETARIAN), lightStew("Chicken salad", CHICKEN), lightStew("Chili", MEAT));

    static int seed;

    static WeeklyMenu propose(LocalDate date, List<Recipe> library, PreschoolLunch lunch) {
        return new MenuPlanner(RandomGeneratorFactory.of("L64X128MixRandom").create(seed++)).propose(
                new PlanningInput(TWO_TWO_THREE.menuPeriod(date), library, HouseholdSettings.defaults(), lunch, java.util.Set.of()));
    }

    @RepeatedTest(20)
    void preschool_fish_counts_so_the_short_menu_gets_meat_or_chicken_for_the_children() {
        var menu = propose(SHORT_MENU, LIBRARY, LUNCH);

        // Wed 9 – Thu 10: fish and vegetarian at preschool.
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 9)).orElseThrow().recipe().category()).isIn(MEAT, CHICKEN);
    }

    @RepeatedTest(20)
    void the_long_menu_still_needs_fish_because_its_wednesday_is_child_free() {
        var menu = propose(LONG_MENU, LIBRARY, LUNCH);

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 14)).orElseThrow().recipe().category()).isEqualTo(FISH);
    }

    @RepeatedTest(20)
    void on_a_preschool_free_day_the_preschool_lunch_does_not_count() {
        var noPreschoolWednesday = new PreschoolLunch(LUNCH.byWeekday(), Set.of(LocalDate.of(2026, 12, 9)));

        var menu = propose(SHORT_MENU, LIBRARY, noPreschoolWednesday);

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 9)).orElseThrow().recipe().category()).isEqualTo(FISH);
    }

    @RepeatedTest(20)
    void a_child_batch_avoids_the_preschool_lunch_category_on_every_day_of_its_block() {
        var noFish = LIBRARY.stream().filter(r -> r.category() != FISH).toList();

        var menu = propose(LONG_MENU, noFish, LUNCH);

        // Mon 14 has vegetarian lunch at preschool.
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 14)).orElseThrow().recipe().category()).isNotEqualTo(VEGETARIAN);
    }

    @org.junit.jupiter.api.Test
    void when_no_fish_is_needed_the_children_get_no_fish_even_if_nothing_else_fits() {
        var onlyFish = List.of(childStew("Fish gratin", FISH), childStew("Salmon lasagne", FISH));

        var menu = propose(SHORT_MENU, onlyFish, LUNCH);

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 9))).isEmpty();
        assertThat(menu.day(LocalDate.of(2026, 12, 9)).markers()).contains(MenuDay.Marker.NO_SUGGESTION);
    }

    @org.junit.jupiter.api.Test
    void the_block_without_the_weeks_fish_never_gets_fish() {
        var onlyFish = List.of(childStew("Fish gratin", FISH), childStew("Salmon lasagne", FISH));

        var menu = propose(LONG_MENU, onlyFish, PreschoolLunch.none());

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 14)).orElseThrow().recipe().category()).isEqualTo(FISH);
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 18))).isEmpty();
    }
}
