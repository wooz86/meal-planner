package mealplanner.menu;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Weekly menu (veckomeny): the menu days from one shopping day up to the day before the next, and their batches. */
public record WeeklyMenu(LocalDate start, LocalDate end, List<MenuDay> days, List<Batch> batches) {

    public WeeklyMenu {
        days = List.copyOf(days);
        batches = List.copyOf(batches);
    }

    public MenuDay day(LocalDate date) {
        return days.stream().filter(d -> d.date().equals(date)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(date + " is not in this menu"));
    }

    public Optional<Batch> batchOn(LocalDate date) {
        return batches.stream().filter(b -> b.days().contains(date)).findFirst();
    }
}
