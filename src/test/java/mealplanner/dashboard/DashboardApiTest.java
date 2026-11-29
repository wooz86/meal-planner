package mealplanner.dashboard;

import mealplanner.ApiTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;

class DashboardApiTest extends ApiTest {

    @Autowired
    JdbcClient db;

    @BeforeEach
    void aShortMenuWithFishGratin() {
        for (String table : List.of("shopping_tick", "menu_day", "menu_batch", "weekly_menu", "recipe", "custody_pattern",
                "day_override", "moved_shopping_day", "household_settings", "preschool_free_day")) {
            db.sql("delete from " + table).update();
        }
        http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(2, 2, 3), "startDate", "2026-11-30",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Void.class);
        http.postForEntity("/api/recipes", Map.of("name", "Fiskgratäng", "category", "fish", "servings", 4,
                "tags", List.of("main-course", "child-friendly", "keeps")), Void.class);
        Map<?, ?> menu = http.postForObject("/api/menus", Map.of("date", "2026-12-07"), Map.class);
        http.exchange("/api/menus/" + menu.get("id") + "/days/2026-12-11", org.springframework.http.HttpMethod.PATCH,
                new org.springframework.http.HttpEntity<>(Map.of("decision", "NO_DINNER")), Map.class);
    }

    @AfterEach
    void realTime() {
        clock.reset();
    }

    Map<?, ?> dashboardAt(LocalDate date, int hour, int minute) {
        clock.set(date, hour, minute);
        return http.getForObject("/api/dashboard/today", Map.class);
    }

    @Test
    void today_is_the_cooking_day_and_tomorrow_eats_the_same_batch() {
        Map<?, ?> dashboard = dashboardAt(LocalDate.of(2026, 12, 9), 16, 0);

        assertThat(dashboard.get("today")).asInstanceOf(MAP)
                .containsEntry("date", "2026-12-09").containsEntry("decision", "RECIPE")
                .containsEntry("recipeName", "Fiskgratäng").containsEntry("dayType", "CHILD_DAY").containsEntry("cookingDay", true);
        assertThat(dashboard.get("tomorrow")).asInstanceOf(MAP)
                .containsEntry("recipeName", "Fiskgratäng").containsEntry("cookingDay", false);
        assertThat(dashboard.get("menuStatus")).isEqualTo("PROPOSAL");
        assertThat((String) dashboard.get("summary")).hasSizeLessThanOrEqualTo(255).contains("Fiskgratäng");
    }

    @Test
    void today_follows_the_households_time_zone_around_midnight() {
        assertThat(dashboardAt(LocalDate.of(2026, 12, 10), 23, 59).get("today")).asInstanceOf(MAP).containsEntry("date", "2026-12-10");
        assertThat(dashboardAt(LocalDate.of(2026, 12, 11), 0, 1).get("today")).asInstanceOf(MAP)
                .containsEntry("date", "2026-12-11").containsEntry("decision", "NO_DINNER");
    }

    @Test
    void between_two_menus_tomorrow_has_no_plan_yet() {
        Map<?, ?> dashboard = dashboardAt(LocalDate.of(2026, 12, 12), 12, 0);

        assertThat(dashboard.get("today")).asInstanceOf(MAP).containsEntry("date", "2026-12-12");
        assertThat(dashboard.get("tomorrow")).asInstanceOf(MAP)
                .containsEntry("date", "2026-12-13").containsEntry("decision", null).containsEntry("dayType", "CHILD_FREE");
    }
}
