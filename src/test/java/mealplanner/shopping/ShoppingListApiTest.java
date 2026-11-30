package mealplanner.shopping;

import mealplanner.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

class ShoppingListApiTest extends ApiTest {

    @Autowired
    JdbcClient db;

    Object menuId;
    Object bologneseId;
    Object fishGratinId;

    @BeforeEach
    void aMenuWithOneChildBatch() {
        clock.reset();
        for (String table : List.of("shopping_tick", "menu_day", "menu_batch", "weekly_menu", "recipe", "custody_pattern",
                "day_override", "moved_shopping_day", "household_settings", "preschool_free_day")) {
            db.sql("delete from " + table).update();
        }
        http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(2, 2, 3), "startDate", "2026-11-30",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Void.class);
        fishGratinId = http.postForObject("/api/recipes", Map.of("name", "Fish gratin", "category", "fish", "servings", 4,
                "tags", List.of("main-course", "child-friendly", "keeps"),
                "ingredients", List.of(Map.of("item", "cod fillet", "quantity", 600, "unit", "g"),
                        Map.of("item", "yellow onion", "quantity", 1, "unit", "pcs"))), Map.class).get("id");
        bologneseId = http.postForObject("/api/recipes", Map.of("name", "Bolognese", "category", "meat", "servings", 4,
                "tags", List.of("main-course", "child-friendly"),
                "ingredients", List.of(Map.of("item", "minced beef", "quantity", 500, "unit", "g"), Map.of("item", "salt"))), Map.class).get("id");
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
    void a_ticked_line_leaves_the_list_when_the_menu_no_longer_needs_it_and_returns_ticked_when_it_does() {
        var tick = http.postForEntity("/api/menus/" + menuId + "/shopping-list/ticks", Map.of("item", "cod fillet", "unit", "g"), Void.class);
        assertThat(tick.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        for (String day : List.of("2026-12-09", "2026-12-10")) {
            http.postForObject("/api/menus/" + menuId + "/days/" + day + "/swap", Map.of("recipeId", bologneseId), Map.class);
        }
        Map<?, ?> withoutFish = http.getForObject("/api/menus/" + menuId + "/shopping-list", Map.class);
        assertThat(((List<?>) withoutFish.get("lines")).stream().map(l -> (Object) ((Map<?, ?>) l).get("item")).toList())
                .containsExactly("minced beef", "salt");

        http.postForObject("/api/menus/" + menuId + "/days/2026-12-10/swap", Map.of("recipeId", fishGratinId), Map.class);
        Map<?, ?> fishAgain = http.getForObject("/api/menus/" + menuId + "/shopping-list", Map.class);
        assertThat(fishAgain.get("lines")).asInstanceOf(LIST).contains(
                Map.of("item", "cod fillet", "quantity", 450, "unit", "g", "ticked", true));
    }

    @Test
    void an_item_can_be_unticked() {
        http.postForEntity("/api/menus/" + menuId + "/shopping-list/ticks", Map.of("item", "yellow onion", "unit", "pcs"), Void.class);

        http.postForEntity("/api/menus/" + menuId + "/shopping-list/unticks", Map.of("item", "yellow onion", "unit", "pcs"), Void.class);

        Map<?, ?> list = http.getForObject("/api/menus/" + menuId + "/shopping-list", Map.class);
        assertThat((List<?>) list.get("lines")).filteredOn(l -> "yellow onion".equals(((Map<?, ?>) l).get("item")))
                .singleElement().satisfies(l -> assertThat(((Map<?, ?>) l).get("ticked")).isEqualTo(false));
    }

    @Test
    void the_export_is_plain_text_with_one_line_per_item_still_to_buy() {
        http.postForEntity("/api/menus/" + menuId + "/shopping-list/ticks", Map.of("item", "yellow onion", "unit", "pcs"), Void.class);

        var export = http.getForEntity("/api/menus/" + menuId + "/shopping-list/export", String.class);

        assertThat(export.getHeaders().getContentType().toString()).isEqualTo("text/plain;charset=UTF-8");
        assertThat(export.getBody()).isEqualTo("cod fillet 900 g\n");
    }

    @Test
    void an_item_without_a_quantity_is_exported_by_name_only() {
        for (String day : List.of("2026-12-09", "2026-12-10")) {
            http.postForObject("/api/menus/" + menuId + "/days/" + day + "/swap", Map.of("recipeId", bologneseId), Map.class);
        }

        var export = http.getForObject("/api/menus/" + menuId + "/shopping-list/export", String.class);

        assertThat(export).isEqualTo("minced beef 750 g\nsalt\n");
    }

    @Test
    void there_is_no_export_for_an_unknown_menu() {
        var export = http.getForEntity("/api/menus/999999/shopping-list/export", String.class);

        assertThat(export.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void the_next_shopping_trips_export_before_the_shopping_day_is_the_menu_that_starts_on_it() {
        Object nextMenuId = http.postForObject("/api/menus", Map.of("date", "2026-12-13"), Map.class).get("id");
        clock.set(LocalDate.of(2026, 12, 12), 18, 0);

        var next = http.getForObject("/api/shopping-list/export/next", String.class);

        assertThat(next).isNotEmpty()
                .isEqualTo(http.getForObject("/api/menus/" + nextMenuId + "/shopping-list/export", String.class));
    }

    @Test
    void on_the_shopping_day_the_next_shopping_trip_is_todays() {
        clock.set(LocalDate.of(2026, 12, 7), 9, 0);

        var next = http.getForObject("/api/shopping-list/export/next", String.class);

        assertThat(next).isEqualTo("cod fillet 900 g\nyellow onion 1.5 pcs\n");
    }

    @Test
    void there_is_no_export_for_the_next_shopping_trip_before_its_menu_is_made() {
        clock.set(LocalDate.of(2026, 12, 8), 9, 0);

        var next = http.getForEntity("/api/shopping-list/export/next", String.class);

        assertThat(next.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
