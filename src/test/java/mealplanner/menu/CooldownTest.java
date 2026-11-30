package mealplanner.menu;

import mealplanner.recipes.Recipe;
import org.junit.jupiter.api.RepeatedTest;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGeneratorFactory;

import static mealplanner.menu.Fixtures.SHORT_MENU;
import static mealplanner.menu.Fixtures.TWO_TWO_THREE;
import static mealplanner.menu.Fixtures.childStew;
import static mealplanner.menu.Fixtures.lightStew;
import static mealplanner.recipes.Category.CHICKEN;
import static mealplanner.recipes.Category.FISH;
import static mealplanner.recipes.Category.MEAT;
import static mealplanner.recipes.Category.VEGETARIAN;
import static org.assertj.core.api.Assertions.assertThat;

class CooldownTest {

    static final LocalDate WED = LocalDate.of(2026, 12, 9);
    static int seed;

    static WeeklyMenu propose(List<Recipe> library, Set<Recipe> cooldown) {
        return new MenuPlanner(RandomGeneratorFactory.of("L64X128MixRandom").create(seed++)).propose(new PlanningInput(
                TWO_TWO_THREE.menuPeriod(SHORT_MENU), library, HouseholdSettings.defaults(), PreschoolLunch.none(),
                cooldown.stream().map(Recipe::id).collect(java.util.stream.Collectors.toSet())));
    }

    @RepeatedTest(20)
    void a_recipe_from_the_previous_accepted_menu_is_not_proposed_when_something_else_fits() {
        var lastWeek = childStew("Fish gratin", FISH);
        var other = childStew("Salmon lasagne", FISH);

        var menu = propose(List.of(lastWeek, other, lightStew("Lentil soup", VEGETARIAN)), Set.of(lastWeek));

        assertThat(menu.batchOn(WED).orElseThrow().recipe()).isEqualTo(other);
        assertThat(menu.day(WED).markers()).doesNotContain(MenuDay.Marker.REPEATED_FROM_LAST_WEEK);
    }

    @RepeatedTest(5)
    void the_cooldown_gives_way_when_nothing_else_fits_and_the_repeat_is_marked() {
        var lastWeek = childStew("Fish gratin", FISH);

        var menu = propose(List.of(lastWeek), Set.of(lastWeek));

        assertThat(menu.batchOn(WED).orElseThrow().recipe()).isEqualTo(lastWeek);
        assertThat(menu.day(WED).markers()).contains(MenuDay.Marker.REPEATED_FROM_LAST_WEEK);
        assertThat(menu.day(LocalDate.of(2026, 12, 10)).markers()).contains(MenuDay.Marker.REPEATED_FROM_LAST_WEEK);
    }

    @RepeatedTest(20)
    void the_category_target_gives_way_before_the_cooldown_does() {
        var lastWeeksFish = childStew("Fish gratin", FISH);
        var chicken = childStew("Chicken stew", CHICKEN);

        var menu = propose(List.of(lastWeeksFish, chicken, childStew("Bolognese", MEAT)), Set.of(lastWeeksFish));

        assertThat(menu.batchOn(WED).orElseThrow().recipe()).isNotEqualTo(lastWeeksFish);
    }
}
