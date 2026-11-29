package mealplanner.schedule;

import java.time.LocalDate;

/** One date of the schedule and what the schedule says about it. */
public record ScheduleDay(LocalDate date, DayType dayType) {
}
