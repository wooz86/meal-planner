package mealplanner;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** A clock that tests can set. It runs on system time until a test sets it. */
public final class TestClock extends Clock {

    private final ZoneId zone;
    private volatile Instant fixed;

    public TestClock(ZoneId zone) {
        this.zone = zone;
    }

    /** Sets the time to the given local date and time in the household's zone. */
    public void set(LocalDate date, int hour, int minute) {
        fixed = date.atTime(hour, minute).atZone(zone).toInstant();
    }

    public void reset() {
        fixed = null;
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Instant instant() {
        return fixed != null ? fixed : Instant.now();
    }
}
