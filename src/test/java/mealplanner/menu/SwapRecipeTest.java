package mealplanner.menu;

import mealplanner.recipes.Recipe;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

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

class SwapRecipeTest {

    static final LocalDate WED = LocalDate.of(2026, 12, 9);
    static final LocalDate THU = LocalDate.of(2026, 12, 10);
    static final Recipe FISH_GRATIN = childStew("Fiskgratäng", FISH);
    static final Recipe CHICKEN_STEW = childStew("Kycklinggryta", CHICKEN);
    static final Recipe BOLOGNESE = childStew("Köttfärssås", MEAT);
    static final Recipe LENTIL_SOUP = lightStew("Linssoppa", VEGETARIAN);
    static int seed;

    static PlanningInput input(Set<Long> cooldown) {
        return new PlanningInput(TWO_TWO_THREE.menuPeriod(SHORT_MENU), List.of(FISH_GRATIN, CHICKEN_STEW, BOLOGNESE, LENTIL_SOUP),
                HouseholdSettings.defaults(), PreschoolLunch.none(), cooldown);
    }

    static MenuPlanner planner() {
        return new MenuPlanner(RandomGeneratorFactory.of("L64X128MixRandom").create(seed++));
    }

    @Test
    void swapping_the_cooking_day_moves_the_cooking_of_the_rest_of_the_batch_to_the_next_day() {
        var menu = planner().propose(input(Set.of()));

        var swapped = menu.withRecipe(WED, CHICKEN_STEW);

        assertThat(swapped.batchOn(WED).orElseThrow().recipe()).isEqualTo(CHICKEN_STEW);
        assertThat(swapped.batchOn(WED).orElseThrow().days()).containsExactly(WED);
        assertThat(swapped.batchOn(THU).orElseThrow().recipe()).isEqualTo(FISH_GRATIN);
        assertThat(swapped.batchOn(THU).orElseThrow().cookingDay()).isEqualTo(THU);
    }

    @RepeatedTest(20)
    void a_random_swap_picks_another_fitting_recipe_that_is_not_in_the_menu_and_not_under_cooldown() {
        var menu = planner().propose(input(Set.of()));

        var swapped = planner().swap(menu, WED, input(Set.of(BOLOGNESE.id())));

        assertThat(swapped.batchOn(WED).orElseThrow().recipe()).isEqualTo(CHICKEN_STEW);
    }

    @Test
    void alternatives_for_a_day_show_which_recipes_are_under_cooldown() {
        var menu = planner().propose(input(Set.of()));

        var alternatives = planner().alternatives(menu, WED, input(Set.of(BOLOGNESE.id())));

        assertThat(alternatives).containsExactlyInAnyOrder(
                new Alternative(CHICKEN_STEW, false),
                new Alternative(BOLOGNESE, true));
    }

    @Test
    void choosing_the_same_recipe_for_the_next_day_of_the_block_extends_its_batch() {
        var menu = planner().propose(input(Set.of()));

        var swapped = menu.withRecipe(WED, CHICKEN_STEW).withRecipe(THU, CHICKEN_STEW);

        assertThat(swapped.batches()).filteredOn(b -> b.recipe().equals(CHICKEN_STEW)).singleElement()
                .satisfies(b -> assertThat(b.days()).containsExactly(WED, THU));
    }

    @Test
    void a_recipe_already_elsewhere_in_the_menu_cannot_be_chosen_again() {
        var menu = planner().propose(input(Set.of()));
        var mondaysSoup = menu.batchOn(LocalDate.of(2026, 12, 7)).orElseThrow().recipe();

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> menu.withRecipe(LocalDate.of(2026, 12, 11), mondaysSoup))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void a_chosen_recipe_must_fit_the_day_type() {
        var menu = planner().propose(input(Set.of()));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> menu.withRecipe(WED, LENTIL_SOUP))
                .isInstanceOf(IllegalArgumentException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> menu.withRecipe(LocalDate.of(2026, 12, 11), BOLOGNESE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
