package mealplanner.schedule;

import java.time.LocalDate;
import java.util.List;

/**
 * The household's child-day schedule (barndagsschema) and everything derived from it.
 */
public final class HouseholdSchedule {

    private final CustodyPattern pattern;

    private HouseholdSchedule(CustodyPattern pattern) {
        this.pattern = pattern;
    }

    public static HouseholdSchedule of(CustodyPattern pattern) {
        return new HouseholdSchedule(pattern);
    }

    public DayType dayType(LocalDate date) {
        return pattern.dayType(date);
    }

    /** Day types for each date from {@code from} to {@code to}, both inclusive. */
    public List<DayType> dayTypes(LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1)).map(this::dayType).toList();
    }
}
