package mealplanner.menu;

import mealplanner.recipes.Category;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Preschool lunch (förskolemat): the category the preschool serves for lunch on each weekday, from a fixed
 * weekly schedule. A weekday where the preschool may serve several categories is left out and has no
 * preschool lunch. On a preschool-free day (förskolefri dag), such as a holiday or VAB, the lunch does not count.
 */
public record PreschoolLunch(Map<DayOfWeek, Category> byWeekday, Set<LocalDate> preschoolFreeDays) {

    public PreschoolLunch {
        byWeekday = byWeekday == null ? Map.of() : Map.copyOf(byWeekday);
        preschoolFreeDays = preschoolFreeDays == null ? Set.of() : Set.copyOf(preschoolFreeDays);
        if (byWeekday.containsKey(DayOfWeek.SATURDAY) || byWeekday.containsKey(DayOfWeek.SUNDAY)) {
            throw new IllegalArgumentException("the preschool serves lunch on weekdays only");
        }
    }

    public static PreschoolLunch none() {
        return new PreschoolLunch(Map.of(), Set.of());
    }

    public Optional<Category> on(LocalDate date) {
        if (preschoolFreeDays.contains(date)) {
            return Optional.empty();
        }
        return Optional.ofNullable(byWeekday.get(date.getDayOfWeek()));
    }
}
