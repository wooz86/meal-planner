package mealplanner.menu;

import mealplanner.ApiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.MAP;

class SettingsApiTest extends ApiTest {

    @Autowired
    JdbcClient db;

    @BeforeEach
    void noSettings() {
        db.sql("delete from household_settings").update();
    }

    @Test
    void settings_default_to_three_eaters_on_child_days_and_one_on_child_free_days() {
        Map<?, ?> settings = http.getForObject("/api/settings", Map.class);

        assertThat(settings.get("childDayEaters")).isEqualTo(3);
        assertThat(settings.get("childFreeEaters")).isEqualTo(1);
    }

    @Test
    void category_targets_for_child_free_days_can_be_saved_and_read() {
        var saved = http.exchange("/api/settings", org.springframework.http.HttpMethod.PUT, new org.springframework.http.HttpEntity<>(Map.of(
                "childDayEaters", 3, "childFreeEaters", 1,
                "childFreeTargets", Map.of("vegetarian", Map.of("min", 1), "meat", Map.of("min", 0, "max", 0)))), Map.class);
        assertThat(saved.getStatusCode()).isEqualTo(HttpStatus.OK);

        Map<?, ?> settings = http.getForObject("/api/settings", Map.class);

        assertThat(settings.get("childFreeTargets")).asInstanceOf(MAP)
                .containsEntry("vegetarian", Map.of("min", 1))
                .containsEntry("meat", Map.of("min", 0, "max", 0));
    }

    @Test
    void an_impossible_category_target_is_rejected() {
        var response = http.exchange("/api/settings", org.springframework.http.HttpMethod.PUT, new org.springframework.http.HttpEntity<>(Map.of(
                "childDayEaters", 3, "childFreeEaters", 1,
                "childFreeTargets", Map.of("fish", Map.of("min", 2, "max", 1)))), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
