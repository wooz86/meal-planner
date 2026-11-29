package mealplanner;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;
import java.util.random.RandomGenerator;

/**
 * The clock and the random source are beans so that tests can replace them and stay deterministic.
 */
@Configuration
class TimeConfig {

    @Bean
    Clock clock(@Value("${mealplanner.time-zone:Europe/Stockholm}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }

    @Bean
    RandomGenerator random() {
        return RandomGenerator.getDefault();
    }
}
