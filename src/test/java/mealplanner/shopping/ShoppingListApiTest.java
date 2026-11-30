package mealplanner.shopping;

import mealplanner.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

class ShoppingListApiTest extends ApiTest {

    @Autowired
    JdbcClient db;

    Object menuId;
    Object bologneseId;

    @BeforeEach
    void aMenuWithOneChildBatch() {
        for (String table : List.of("shopping_tick", "menu_day", "menu_batch", "weekly_menu", "recipe", "custody_pattern",
                "day_override", "moved_shopping_day", "household_settings", "preschool_free_day")) {
            db.sql("delete from " + table).update();
        }
        http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(2, 2, 3), "startDate", "2026-11-30",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Void.class);
        http.postForEntity("/api/recipes", Map.of("name", "Fish gratin", "category", "fish", "servings", 4,
                "tags", List.of("main-course", "child-friendly", "keeps"),
                "ingredients", List.of(Map.of("item", "cod fillet", "quantity", 600, "unit", "g"),
                        Map.of("item", "yellow onion", "quantity", 1, "unit", "pcs"))), Void.class);
        bologneseId = http.postForObject("/api/recipes", Map.of("name", "Bolognese", "category", "meat", "servings", 4,
                "tags", List.of("main-course", "child-friendly"),
                "ingredients", List.of(Map.of("item", "minced beef", "quantity", 500, "unit", "g"))), Map.class).get("id");
        menuId = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class).get("id");
    }

    @Test
    void the_shopping_list_has_the_menus_ingredients_scaled_for_everyone_who_eats_them() {
        Map<?, ?> list = http.getForObject("/api/menus/" + menuId + "/shopping-list", Map.class);

        // Wed–Thu, three eaters each day: six portions of a recipe for four.
        assertThat(list.get("lines")).asInstanceOf(LIST).containsExactly(
                Map.of("item", "cod fillet", "quantity", 900, "unit", "g", "ticked", false),
                Map.of("item", "yellow onion", "quantity", 1.5, "unit", "pcs", "ticked", false));
    }

    @Test
    void a_ticked_item_stays_ticked_and_on_the_list_when_the_menu_no_longer_needs_it() {
        var tick = http.postForEntity("/api/menus/" + menuId + "/shopping-list/ticks", Map.of("item", "cod fillet", "unit", "g"), Void.class);
        assertThat(tick.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        for (String day : List.of("2026-12-09", "2026-12-10")) {
            http.postForObject("/api/menus/" + menuId + "/days/" + day + "/swap", Map.of("recipeId", bologneseId), Map.class);
        }
        Map<?, ?> list = http.getForObject("/api/menus/" + menuId + "/shopping-list", Map.class);

        assertThat(list.get("lines")).asInstanceOf(LIST).containsExactly(
                Map.of("item", "cod fillet", "quantity", 900, "unit", "g", "ticked", true),
                Map.of("item", "minced beef", "quantity", 750, "unit", "g", "ticked", false));
    }

    @Test
    void an_item_can_be_unticked() {
        http.postForEntity("/api/menus/" + menuId + "/shopping-list/ticks", Map.of("item", "yellow onion", "unit", "pcs"), Void.class);

        http.postForEntity("/api/menus/" + menuId + "/shopping-list/unticks", Map.of("item", "yellow onion", "unit", "pcs"), Void.class);

        Map<?, ?> list = http.getForObject("/api/menus/" + menuId + "/shopping-list", Map.class);
        assertThat((List<?>) list.get("lines")).filteredOn(l -> "yellow onion".equals(((Map<?, ?>) l).get("item")))
                .singleElement().satisfies(l -> assertThat(((Map<?, ?>) l).get("ticked")).isEqualTo(false));
    }
}
