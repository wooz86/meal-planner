package mealplanner.shopping;

import mealplanner.menu.Batch;
import mealplanner.menu.DayDecision;
import mealplanner.menu.MenuDay;
import mealplanner.menu.WeeklyMenu;
import mealplanner.recipes.Category;
import mealplanner.recipes.Recipe;
import mealplanner.recipes.Recipe.Ingredient;
import mealplanner.schedule.DayType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ShoppingListTest {

    static final LocalDate MON = LocalDate.of(2026, 12, 7);
    static final LocalDate TUE = MON.plusDays(1);
    static final LocalDate WED = MON.plusDays(2);
    static final LocalDate THU = MON.plusDays(3);

    static Ingredient ingredient(String item, String quantity, String unit) {
        return new Ingredient(item, quantity == null ? null : new BigDecimal(quantity), unit, null);
    }

    static Recipe recipe(long id, int servings, Ingredient... ingredients) {
        return new Recipe(id, "Recept " + id, Category.VEGETARIAN, servings, false, 30, Set.of("main-course"), List.of(ingredients), "");
    }

    static MenuDay day(LocalDate date, DayType type, DayDecision decision, int eaters) {
        return new MenuDay(date, type, decision, eaters, Set.of());
    }

    @Test
    void ingredients_are_scaled_by_everyone_who_eats_the_batch_divided_by_the_serving_count() {
        // Wed–Thu, three eaters each day: six portions from a recipe for four.
        var gratin = recipe(1, 4, ingredient("cod fillet", "600", "g"), ingredient("yellow onion", "1", "pcs"));
        var menu = new WeeklyMenu(WED, THU,
                List.of(day(WED, DayType.CHILD_DAY, DayDecision.RECIPE, 3), day(THU, DayType.CHILD_DAY, DayDecision.RECIPE, 3)),
                List.of(new Batch(gratin, List.of(WED, THU))));

        assertThat(ShoppingList.of(menu).lines()).containsExactly(
                new ShoppingLine("cod fillet", new BigDecimal("900"), "g"),
                new ShoppingLine("yellow onion", new BigDecimal("1.5"), "pcs"));
    }

    @Test
    void the_same_item_is_merged_across_batches_and_metric_units_are_converted() {
        var soup = recipe(1, 2, ingredient("yellow onion", "200", "g"), ingredient("cream", "2", "dl"), ingredient("oil", "1", "tbsp"));
        var stew = recipe(2, 2, ingredient("yellow onion", "0,5".replace(',', '.'), "kg"), ingredient("cream", "1", "l"),
                ingredient("oil", "2", "tsp"), ingredient("yellow onion", "1", "pcs"));
        var menu = new WeeklyMenu(MON, TUE,
                List.of(day(MON, DayType.CHILD_FREE, DayDecision.RECIPE, 2), day(TUE, DayType.CHILD_FREE, DayDecision.RECIPE, 2)),
                List.of(new Batch(soup, List.of(MON)), new Batch(stew, List.of(TUE))));

        assertThat(ShoppingList.of(menu).lines()).containsExactly(
                new ShoppingLine("cream", new BigDecimal("1200"), "ml"),
                new ShoppingLine("oil", new BigDecimal("25"), "ml"),
                new ShoppingLine("yellow onion", new BigDecimal("700"), "g"),
                new ShoppingLine("yellow onion", new BigDecimal("1"), "pcs"));
    }

    @Test
    void leftovers_days_and_no_dinner_add_nothing_and_unquantified_ingredients_are_listed_once() {
        var pasta = recipe(1, 4, ingredient("spaghetti", "400", "g"), ingredient("salt and black pepper", null, null));
        var menu = new WeeklyMenu(MON, WED,
                List.of(day(MON, DayType.CHILD_DAY, DayDecision.RECIPE, 4), day(TUE, DayType.CHILD_DAY, DayDecision.LEFTOVERS_DAY, 3),
                        day(WED, DayType.CHILD_DAY, DayDecision.NO_DINNER, 3)),
                List.of(new Batch(pasta, List.of(MON))));

        assertThat(ShoppingList.of(menu).lines()).containsExactly(
                new ShoppingLine("salt and black pepper", null, null),
                new ShoppingLine("spaghetti", new BigDecimal("400"), "g"));
    }
}
