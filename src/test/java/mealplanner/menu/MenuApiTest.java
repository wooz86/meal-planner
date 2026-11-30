package mealplanner.menu;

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
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;

class MenuApiTest extends ApiTest {

    @Autowired
    JdbcClient db;

    @BeforeEach
    void household() {
        for (String table : List.of("menu_day", "menu_batch", "weekly_menu", "recipe", "custody_pattern", "day_override", "moved_shopping_day", "household_settings", "preschool_free_day")) {
            db.sql("delete from " + table).update();
        }
        http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(2, 2, 3), "startDate", "2026-11-30",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Void.class);
        recipe("Chicken stew", "chicken", "main-course", "child-friendly", "keeps");
        recipe("Lentil soup", "vegetarian", "main-course", "light", "keeps");
        recipe("Chicken salad", "chicken", "main-course", "light", "keeps");
    }

    @Test
    void a_generated_proposal_is_saved_and_can_be_read_back() {
        var created = http.postForEntity("/api/menus", Map.of("date", "2026-12-09"), Map.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<?, ?> menu = created.getBody();

        assertThat(menu.get("start")).isEqualTo("2026-12-07");
        assertThat(menu.get("end")).isEqualTo("2026-12-12");
        assertThat(menu.get("status")).isEqualTo("PROPOSAL");
        assertThat(menu.get("days")).asInstanceOf(LIST).hasSize(6);

        Map<?, ?> read = http.getForObject("/api/menus/" + menu.get("id"), Map.class);
        var wednesday = (Map<?, ?>) ((List<?>) read.get("days")).get(2);
        assertThat(wednesday.get("date")).isEqualTo("2026-12-09");
        assertThat(wednesday.get("dayType")).isEqualTo("CHILD_DAY");
        assertThat(wednesday.get("decision")).isEqualTo("RECIPE");
        assertThat(wednesday.get("eaters")).isEqualTo(3);
        assertThat(wednesday.get("batch")).asInstanceOf(MAP)
                .containsEntry("recipeName", "Chicken stew")
                .containsEntry("cookingDay", true);
        var thursday = (Map<?, ?>) ((List<?>) read.get("days")).get(3);
        assertThat(thursday.get("batch")).asInstanceOf(MAP).containsEntry("cookingDay", false);
    }

    @Test
    void generating_again_replaces_the_proposal_for_the_same_period() {
        Map<?, ?> first = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);
        Map<?, ?> second = http.postForObject("/api/menus", Map.of("date", "2026-12-10"), Map.class);

        assertThat(second.get("start")).isEqualTo(first.get("start"));
        assertThat(db.sql("select count(*) from weekly_menu").query(Integer.class).single()).isEqualTo(1);
        Map<?, ?> byDate = http.getForObject("/api/menus?date=2026-12-11", Map.class);
        assertThat(byDate.get("id")).isEqualTo(second.get("id"));
    }

    @Test
    void a_menu_day_can_be_set_to_leftovers_day_and_get_another_number_of_eaters() {
        Map<?, ?> menu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);

        var response = http.exchange("/api/menus/" + menu.get("id") + "/days/2026-12-09", org.springframework.http.HttpMethod.PATCH,
                new org.springframework.http.HttpEntity<>(Map.of("decision", "LEFTOVERS_DAY")), Map.class);
        http.exchange("/api/menus/" + menu.get("id") + "/days/2026-12-10", org.springframework.http.HttpMethod.PATCH,
                new org.springframework.http.HttpEntity<>(Map.of("eaters", 4)), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<?, ?> read = http.getForObject("/api/menus/" + menu.get("id"), Map.class);
        var wednesday = (Map<?, ?>) ((List<?>) read.get("days")).get(2);
        var thursday = (Map<?, ?>) ((List<?>) read.get("days")).get(3);
        assertThat(wednesday.get("decision")).isEqualTo("LEFTOVERS_DAY");
        assertThat(wednesday.get("batch")).isNull();
        assertThat(thursday.get("eaters")).isEqualTo(4);
        assertThat(thursday.get("batch")).asInstanceOf(MAP).containsEntry("cookingDay", true);
    }

    @Test
    void preschool_lunch_and_preschool_free_days_steer_the_childrens_fish() {
        db.sql("delete from recipe").update();
        recipe("Fish gratin", "fish", "main-course", "child-friendly", "keeps");
        recipe("Chicken stew", "chicken", "main-course", "child-friendly", "keeps");
        http.put("/api/settings", Map.of("childDayEaters", 3, "childFreeEaters", 1,
                "preschoolLunch", Map.of("WEDNESDAY", "fish")));

        Map<?, ?> withPreschoolFish = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);
        var free = http.postForEntity("/api/schedule/preschool-free-days", Map.of("date", "2026-12-09"), Void.class);
        Map<?, ?> withoutPreschool = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);

        assertThat(free.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(batchOnWednesday(withPreschoolFish)).containsEntry("recipeName", "Chicken stew");
        assertThat(batchOnWednesday(withoutPreschool)).containsEntry("recipeName", "Fish gratin");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> batchOnWednesday(Map<?, ?> menu) {
        return (Map<String, Object>) ((Map<?, ?>) ((List<?>) menu.get("days")).get(2)).get("batch");
    }

    @Test
    void an_accepted_menu_cannot_be_regenerated() {
        Map<?, ?> menu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);

        Map<?, ?> accepted = http.postForObject("/api/menus/" + menu.get("id") + "/accept", null, Map.class);
        var again = http.postForEntity("/api/menus", Map.of("date", "2026-12-07"), Map.class);

        assertThat(accepted.get("status")).isEqualTo("ACCEPTED");
        assertThat(again.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void a_proposal_is_accepted_automatically_the_day_after_its_shopping_day() {
        Map<?, ?> menu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);

        clock.set(java.time.LocalDate.of(2026, 12, 7), 23, 59);
        menuService.acceptDueMenus();
        Map<?, ?> onShoppingDay = http.getForObject("/api/menus/" + menu.get("id"), Map.class);
        clock.set(java.time.LocalDate.of(2026, 12, 8), 0, 1);
        menuService.acceptDueMenus();
        Map<?, ?> dayAfter = http.getForObject("/api/menus/" + menu.get("id"), Map.class);

        assertThat(onShoppingDay.get("status")).isEqualTo("PROPOSAL");
        assertThat(dayAfter.get("status")).isEqualTo("ACCEPTED");
    }

    @Test
    void recipes_in_the_previous_accepted_menu_are_not_proposed_again() {
        db.sql("delete from recipe").update();
        recipe("Fish gratin", "fish", "main-course", "child-friendly", "keeps");
        recipe("Salmon lasagne", "fish", "main-course", "child-friendly", "keeps");
        Map<?, ?> shortMenu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);
        http.postForObject("/api/menus/" + shortMenu.get("id") + "/accept", null, Map.class);
        Object lastWeeksFish = batchOnWednesday(shortMenu).get("recipeName");

        // Regenerate several times: without the cooldown each proposal would repeat last week's fish half of the time.
        for (int i = 0; i < 10; i++) {
            Map<?, ?> longMenu = http.postForObject("/api/menus", Map.of("date", "2026-12-13"), Map.class);
            var monday = (Map<?, ?>) ((Map<?, ?>) ((List<?>) longMenu.get("days")).get(1)).get("batch");
            assertThat(monday.get("recipeName")).isNotEqualTo(lastWeeksFish);
        }
    }

    @Test
    void a_recipe_can_be_swapped_by_hand_and_a_recipe_swapped_out_gets_no_cooldown() {
        db.sql("delete from recipe").update();
        recipe("Fish gratin", "fish", "main-course", "child-friendly", "keeps");
        recipe("Salmon lasagne", "fish", "main-course", "child-friendly", "keeps");
        Map<?, ?> shortMenu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);
        String proposed = (String) batchOnWednesday(shortMenu).get("recipeName");
        Map<?, ?> alternatives = http.getForObject("/api/menus/" + shortMenu.get("id") + "/days/2026-12-09/alternatives", Map.class);
        var other = (Map<?, ?>) ((List<?>) alternatives.get("alternatives")).getFirst();

        // Swap both days of the batch, so the proposed fish is never cooked.
        for (String day : List.of("2026-12-09", "2026-12-10")) {
            http.postForObject("/api/menus/" + shortMenu.get("id") + "/days/" + day + "/swap", Map.of("recipeId", other.get("recipeId")), Map.class);
        }
        http.postForObject("/api/menus/" + shortMenu.get("id") + "/accept", null, Map.class);
        Map<?, ?> longMenu = http.postForObject("/api/menus", Map.of("date", "2026-12-13"), Map.class);

        assertThat(other.get("recipeName")).isNotEqualTo(proposed);
        assertThat(other.get("onCooldown")).isEqualTo(false);
        var monday = (Map<?, ?>) ((Map<?, ?>) ((List<?>) longMenu.get("days")).get(1)).get("batch");
        assertThat(monday.get("recipeName")).isEqualTo(proposed);
    }

    @Test
    void a_random_swap_replaces_only_that_day() {
        Map<?, ?> menu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);
        recipe("Bolognese", "meat", "main-course", "child-friendly", "keeps");

        Map<?, ?> swapped = http.postForObject("/api/menus/" + menu.get("id") + "/days/2026-12-09/swap", Map.of(), Map.class);

        var wednesday = (Map<?, ?>) ((List<?>) swapped.get("days")).get(2);
        var thursday = (Map<?, ?>) ((List<?>) swapped.get("days")).get(3);
        assertThat(((Map<?, ?>) wednesday.get("batch")).get("recipeName")).isEqualTo("Bolognese");
        assertThat(((Map<?, ?>) thursday.get("batch")).get("recipeName")).isEqualTo("Chicken stew");
        assertThat(((Map<?, ?>) thursday.get("batch")).get("cookingDay")).isEqualTo(true);
    }

    @Test
    void a_menu_whose_period_has_ended_can_no_longer_be_changed() {
        Map<?, ?> menu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);
        clock.set(java.time.LocalDate.of(2026, 12, 13), 10, 0);

        var adjust = http.exchange("/api/menus/" + menu.get("id") + "/days/2026-12-09", org.springframework.http.HttpMethod.PATCH,
                new org.springframework.http.HttpEntity<>(Map.of("decision", "NO_DINNER")), Map.class);
        var swap = http.postForEntity("/api/menus/" + menu.get("id") + "/days/2026-12-09/swap", Map.of(), Map.class);

        assertThat(adjust.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(swap.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Autowired
    MenuService menuService;

    @org.junit.jupiter.api.AfterEach
    void realTime() {
        clock.reset();
    }

    private void recipe(String name, String category, String... tags) {
        http.postForEntity("/api/recipes", Map.of("name", name, "category", category, "servings", 4, "tags", List.of(tags)), Void.class);
    }
}
