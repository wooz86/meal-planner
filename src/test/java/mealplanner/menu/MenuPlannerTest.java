package mealplanner.menu;

import mealplanner.recipes.Recipe;
import mealplanner.recipes.Tags;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.random.RandomGenerator;

import static mealplanner.menu.Fixtures.SHORT_MENU;
import static mealplanner.menu.Fixtures.TWO_TWO_THREE;
import static mealplanner.menu.Fixtures.childStew;
import static mealplanner.menu.Fixtures.lightStew;
import static mealplanner.menu.Fixtures.recipe;
import static mealplanner.recipes.Category.CHICKEN;
import static mealplanner.recipes.Category.FISH;
import static mealplanner.recipes.Category.MEAT;
import static mealplanner.recipes.Category.VEGETARIAN;
import static org.assertj.core.api.Assertions.assertThat;

class MenuPlannerTest {

    static WeeklyMenu propose(LocalDate date, List<Recipe> library) {
        return new MenuPlanner(RandomGenerator.of("L64X128MixRandom")).propose(
                new PlanningInput(TWO_TWO_THREE.menuPeriod(date), library, HouseholdSettings.defaults()));
    }

    @Test
    void a_child_day_block_is_one_batch_of_a_child_friendly_recipe_that_keeps_cooked_on_its_first_day() {
        var stew = childStew("Chicken stew", CHICKEN);
        var soup = lightStew("Lentil soup", VEGETARIAN);

        var menu = propose(SHORT_MENU, List.of(stew, soup));

        var childBatch = menu.batchOn(LocalDate.of(2026, 12, 9)).orElseThrow();
        assertThat(childBatch.recipe()).isEqualTo(stew);
        assertThat(childBatch.days()).containsExactly(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 10));
        assertThat(childBatch.cookingDay()).isEqualTo(LocalDate.of(2026, 12, 9));
        assertThat(menu.day(LocalDate.of(2026, 12, 9)).eaters()).isEqualTo(3);
        assertThat(menu.day(LocalDate.of(2026, 12, 9)).decision()).isEqualTo(DayDecision.RECIPE);
    }

    @Test
    void child_free_days_in_a_row_get_one_light_batch_for_one_eater() {
        var stew = childStew("Chicken stew", CHICKEN);
        var soup = lightStew("Lentil soup", VEGETARIAN);
        var salad = lightStew("Chicken salad", CHICKEN);

        var menu = propose(SHORT_MENU, List.of(stew, soup, salad));

        // Mon 7 – Tue 8 and Fri 11 – Sat 12 are child-free.
        var first = menu.batchOn(LocalDate.of(2026, 12, 7)).orElseThrow();
        var second = menu.batchOn(LocalDate.of(2026, 12, 11)).orElseThrow();
        assertThat(first.days()).containsExactly(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8));
        assertThat(second.days()).containsExactly(LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 12));
        assertThat(List.of(first.recipe(), second.recipe())).containsExactlyInAnyOrder(soup, salad);
        assertThat(menu.day(LocalDate.of(2026, 12, 7)).eaters()).isEqualTo(1);
    }

    @Test
    void a_recipe_is_used_at_most_once_per_menu_and_a_day_without_a_fitting_recipe_is_marked() {
        var stew = childStew("Chicken stew", CHICKEN);
        var soup = lightStew("Lentil soup", VEGETARIAN);

        var menu = propose(SHORT_MENU, List.of(stew, soup));

        assertThat(menu.batches()).extracting(Batch::recipe).containsOnlyOnce(soup);
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 11))).isEmpty();
        assertThat(menu.day(LocalDate.of(2026, 12, 11)).markers()).containsExactly(MenuDay.Marker.NO_SUGGESTION);
    }

    @Test
    void when_no_child_friendly_recipe_that_keeps_fits_one_that_does_not_keep_covers_the_first_day_and_the_rest_is_leftovers() {
        var friedSalmon = recipe("Fried salmon", FISH, Tags.CHILD_FRIENDLY);
        var pancakes = recipe("Pancakes", VEGETARIAN, Tags.CHILD_FRIENDLY);

        var menu = propose(SHORT_MENU, List.of(friedSalmon, pancakes));

        assertThat(menu.batchOn(LocalDate.of(2026, 12, 9)).orElseThrow().days()).containsExactly(LocalDate.of(2026, 12, 9));
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 10))).isEmpty();
        assertThat(menu.day(LocalDate.of(2026, 12, 10)).decision()).isEqualTo(DayDecision.LEFTOVERS_DAY);
    }

    @Test
    void child_days_never_get_food_the_children_do_not_eat_and_child_free_days_only_get_light_food() {
        var curry = recipe("Red curry", MEAT, Tags.KEEPS);
        var soup = lightStew("Lentil soup", VEGETARIAN);
        var stew = childStew("Chicken stew", CHICKEN);

        var menu = propose(SHORT_MENU, List.of(curry, soup, stew));

        assertThat(menu.batches()).extracting(Batch::recipe).doesNotContain(curry);
        assertThat(menu.batchOn(LocalDate.of(2026, 12, 9)).orElseThrow().recipe()).isEqualTo(stew);
    }
}
