package mealplanner.menu;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.random.RandomGenerator;

import static mealplanner.menu.Fixtures.SHORT_MENU;
import static mealplanner.menu.Fixtures.TWO_TWO_THREE;
import static mealplanner.menu.Fixtures.childStew;
import static mealplanner.menu.Fixtures.lightStew;
import static mealplanner.recipes.Category.CHICKEN;
import static mealplanner.recipes.Category.VEGETARIAN;
import static org.assertj.core.api.Assertions.assertThat;

class AdjustMenuTest {

    static final LocalDate WED = LocalDate.of(2026, 12, 9);
    static final LocalDate THU = LocalDate.of(2026, 12, 10);

    final WeeklyMenu menu = new MenuPlanner(RandomGenerator.of("L64X128MixRandom")).propose(new PlanningInput(
            TWO_TWO_THREE.menuPeriod(SHORT_MENU),
            List.of(childStew("Chicken stew", CHICKEN), lightStew("Lentil soup", VEGETARIAN), lightStew("Vegetable soup", VEGETARIAN)),
            HouseholdSettings.defaults()));

    @Test
    void a_day_set_to_leftovers_day_leaves_its_batch_and_the_cooking_moves_to_the_next_day() {
        var adjusted = menu.withDecision(WED, DayDecision.LEFTOVERS_DAY);

        assertThat(adjusted.day(WED).decision()).isEqualTo(DayDecision.LEFTOVERS_DAY);
        assertThat(adjusted.batchOn(WED)).isEmpty();
        assertThat(adjusted.batchOn(THU).orElseThrow().cookingDay()).isEqualTo(THU);
    }

    @Test
    void a_batch_whose_days_all_get_no_dinner_disappears() {
        var adjusted = menu.withDecision(WED, DayDecision.NO_DINNER).withDecision(THU, DayDecision.NO_DINNER);

        assertThat(adjusted.batches()).hasSize(menu.batches().size() - 1);
    }

    @Test
    void the_number_of_eaters_can_be_changed_for_a_single_day() {
        var adjusted = menu.withEaters(THU, 5);

        assertThat(adjusted.day(THU).eaters()).isEqualTo(5);
        assertThat(adjusted.day(WED).eaters()).isEqualTo(3);
        assertThat(adjusted.batchOn(THU)).isEqualTo(menu.batchOn(THU));
    }

    @Test
    void a_day_set_back_to_recipe_has_no_batch_until_a_recipe_is_chosen() {
        var adjusted = menu.withDecision(THU, DayDecision.NO_DINNER).withDecision(THU, DayDecision.RECIPE);

        assertThat(adjusted.day(THU).decision()).isEqualTo(DayDecision.RECIPE);
        assertThat(adjusted.batchOn(THU)).isEmpty();
        assertThat(adjusted.day(THU).markers()).contains(MenuDay.Marker.NO_SUGGESTION);
    }
}
