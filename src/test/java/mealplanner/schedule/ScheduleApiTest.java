package mealplanner.schedule;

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

class ScheduleApiTest extends ApiTest {

    @Autowired
    JdbcClient db;

    @BeforeEach
    void noPatterns() {
        db.sql("delete from custody_pattern").update();
        db.sql("delete from moved_shopping_day").update();
        db.sql("delete from day_override").update();
    }

    @Test
    void a_saved_custody_pattern_gives_day_types_for_a_date_range() {
        var saved = http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(2, 2, 3),
                "startDate", "2026-11-30",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Map.class);
        assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        Map<?, ?> days = http.getForObject("/api/schedule/days?from=2026-11-30&to=2026-12-03", Map.class);

        assertThat(days.get("days")).asInstanceOf(LIST).containsExactly(
                Map.of("date", "2026-11-30", "dayType", "CHILD_DAY"),
                Map.of("date", "2026-12-01", "dayType", "CHILD_DAY"),
                Map.of("date", "2026-12-02", "dayType", "CHILD_FREE"),
                Map.of("date", "2026-12-03", "dayType", "CHILD_FREE"));
    }

    @Test
    void the_menu_period_for_a_date_has_its_shopping_day_and_child_day_blocks() {
        saveTwoTwoThree();

        Map<?, ?> period = http.getForObject("/api/schedule/period?date=2026-12-16", Map.class);

        assertThat(period.get("start")).isEqualTo("2026-12-13");
        assertThat(period.get("end")).isEqualTo("2026-12-20");
        assertThat(period.get("childDayBlocks")).asInstanceOf(LIST).containsExactly(
                Map.of("from", "2026-12-14", "to", "2026-12-15", "weekendBlock", false),
                Map.of("from", "2026-12-18", "to", "2026-12-20", "weekendBlock", true));
    }

    @Test
    void a_moved_shopping_day_changes_the_menu_period() {
        saveTwoTwoThree();

        var moved = http.postForEntity("/api/schedule/moved-shopping-days",
                Map.of("original", "2026-12-13", "moved", "2026-12-12"), Map.class);
        assertThat(moved.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        Map<?, ?> period = http.getForObject("/api/schedule/period?date=2026-12-13", Map.class);
        assertThat(period.get("start")).isEqualTo("2026-12-12");
    }

    @Test
    void an_override_and_a_later_pattern_are_reflected_in_day_types() {
        saveTwoTwoThree();
        http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(7, 7),
                "startDate", "2027-01-04",
                "effectiveFrom", "2027-01-04",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Void.class);
        var override = http.postForEntity("/api/schedule/overrides", Map.of("date", "2026-12-02", "dayType", "CHILD_DAY"), Void.class);
        assertThat(override.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        Map<?, ?> before = http.getForObject("/api/schedule/days?from=2026-12-02&to=2026-12-02", Map.class);
        Map<?, ?> after = http.getForObject("/api/schedule/days?from=2027-01-08&to=2027-01-08", Map.class);

        assertThat(before.get("days")).asInstanceOf(LIST).containsExactly(Map.of("date", "2026-12-02", "dayType", "CHILD_DAY"));
        assertThat(after.get("days")).asInstanceOf(LIST).containsExactly(Map.of("date", "2027-01-08", "dayType", "CHILD_DAY"));
    }

    @Test
    void a_removed_override_falls_back_to_the_pattern() {
        saveTwoTwoThree();
        http.postForEntity("/api/schedule/overrides", Map.of("date", "2026-12-02", "dayType", "CHILD_DAY"), Void.class);

        http.delete("/api/schedule/overrides/2026-12-02");

        Map<?, ?> days = http.getForObject("/api/schedule/days?from=2026-12-02&to=2026-12-02", Map.class);
        assertThat(days.get("days")).asInstanceOf(LIST).containsExactly(Map.of("date", "2026-12-02", "dayType", "CHILD_FREE"));
    }

    private void saveTwoTwoThree() {
        http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(2, 2, 3),
                "startDate", "2026-11-30",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Void.class);
    }

    @Test
    void an_invalid_custody_pattern_is_rejected() {
        var response = http.postForEntity("/api/schedule/patterns", Map.of(
                "blocks", List.of(2, 0, 3),
                "startDate", "2026-11-30",
                "shoppingRule", Map.of("preferred", "SUNDAY", "fallback", "MONDAY")), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void day_types_without_any_custody_pattern_are_a_conflict() {
        var response = http.getForEntity("/api/schedule/days?from=2026-11-30&to=2026-12-03", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
