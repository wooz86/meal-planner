package mealplanner.menu;

import mealplanner.recipes.Recipe;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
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

class CategoryTargetsTest {

    static final List<Recipe> LIBRARY = List.of(
            childStew("Fish gratin", FISH), childStew("Salmon lasagne", FISH),
            childStew("Bolognese", MEAT), childStew("Chicken stew", CHICKEN), childStew("Lentil stew", VEGETARIAN),
            lightStew("Lentil soup", VEGETARIAN), lightStew("Chicken salad", CHICKEN), lightStew("Chili", MEAT),
            lightStew("Fish soup", FISH));

    static int seed;

    static WeeklyMenu propose(LocalDate date, List<Recipe> library, HouseholdSettings settings) {
        RandomGenerator random = RandomGeneratorFactory.of("L64X128MixRandom").create(seed++);
        return new MenuPlanner(random).propose(new PlanningInput(TWO_TWO_THREE.menuPeriod(date), library, settings));
    }

    static long childFish(WeeklyMenu menu) {
        return menu.batches().stream()
                .filter(b -> menu.day(b.cookingDay()).dayType() == mealplanner.schedule.DayType.CHILD_DAY)
                .filter(b -> b.recipe().category() == FISH).count();
    }

    @RepeatedTest(20)
    void the_children_get_exactly_one_fish_per_menu_in_the_weekday_block() {
        var menu = propose(LONG_MENU, LIBRARY, HouseholdSettings.defaults());

        assertThat(childFish(menu)).isEqualTo(1);
        // Mon 14 – Tue 15 is the weekday block; Fri 18 – Sun 20 is the weekend block.
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 14)).orElseThrow().recipe().category()).isEqualTo(FISH);
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 18)).orElseThrow().recipe().category()).isNotEqualTo(FISH);
    }

    @RepeatedTest(10)
    void a_menu_with_a_single_child_day_block_gets_fish_there() {
        var menu = propose(SHORT_MENU, LIBRARY, HouseholdSettings.defaults());

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 9)).orElseThrow().recipe().category()).isEqualTo(FISH);
    }

    @Test
    void without_any_fish_the_target_gives_way_and_the_block_still_gets_a_recipe() {
        var noFish = LIBRARY.stream().filter(r -> r.category() != FISH).toList();

        var menu = propose(SHORT_MENU, noFish, HouseholdSettings.defaults());

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 9))).isPresent();
    }

    @RepeatedTest(20)
    void category_targets_for_child_free_days_are_respected_when_the_library_allows() {
        var settings = HouseholdSettings.defaults().withChildFreeTargets(Map.of(
                VEGETARIAN, new CategoryTarget(1, null),
                MEAT, new CategoryTarget(0, 0)));

        var menu = propose(SHORT_MENU, LIBRARY, settings);

        var childFree = menu.batches().stream()
                .filter(b -> menu.day(b.cookingDay()).dayType() == mealplanner.schedule.DayType.CHILD_FREE)
                .map(b -> b.recipe().category()).toList();
        assertThat(childFree).contains(VEGETARIAN).doesNotContain(MEAT);
    }

    @Test
    void a_maximum_that_cannot_be_kept_gives_way_instead_of_leaving_a_day_without_food() {
        var onlyMeat = List.of(childStew("Bolognese", MEAT), lightStew("Chili", MEAT), lightStew("Goulash soup", MEAT));
        var settings = HouseholdSettings.defaults().withChildFreeTargets(Map.of(MEAT, new CategoryTarget(0, 0)));

        var menu = propose(SHORT_MENU, onlyMeat, settings);

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 7))).isPresent();
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 11))).isPresent();
    }
}
