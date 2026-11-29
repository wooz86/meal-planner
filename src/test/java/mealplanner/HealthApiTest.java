package mealplanner;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HealthApiTest extends ApiTest {

    @Test
    void health_answers_ok_when_the_database_is_reachable() {
        var response = http.getForEntity("/api/health", Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("status", "ok").containsEntry("database", "ok");
    }
}
