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
