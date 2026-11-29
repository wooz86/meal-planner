package mealplanner.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/**
 * Child-day block (barndagsblock): consecutive child days within one weekly menu. It is cooked as exactly one batch.
 * A weekend block (helgblock) includes a Saturday or Sunday; any other block is a weekday block (vardagsblock).
 */
public record ChildDayBlock(LocalDate from, LocalDate to) {

    public List<LocalDate> dates() {
        return from.datesUntil(to.plusDays(1)).toList();
    }

    public int length() {
        return dates().size();
    }

    public boolean isWeekendBlock() {
        return dates().stream().anyMatch(d -> d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY);
    }

    public boolean startsOnFriday() {
        return from.getDayOfWeek() == DayOfWeek.FRIDAY;
    }
}
