package mealplanner;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base for tests at the HTTP API seam: the whole application against a real Postgres.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ApiTest.Containers.class)
public abstract class ApiTest {

    @Autowired
    protected TestRestTemplate http;

    @Autowired
    protected TestClock clock;

    @TestConfiguration(proxyBeanMethods = false)
    static class Containers {
        @Bean
        @ServiceConnection
        PostgreSQLContainer<?> postgres() {
            return new PostgreSQLContainer<>("pgvector/pgvector:pg17");
        }

        @Bean
        @Primary
        TestClock testClock() {
            return new TestClock(java.time.ZoneId.of("Europe/Stockholm"));
        }
    }
}
