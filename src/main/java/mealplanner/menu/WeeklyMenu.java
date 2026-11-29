package mealplanner.menu;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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

    /**
     * Sets the day decision for one day. The day leaves its batch; if it was the cooking day, the cooking moves
     * to the next day of the batch. A day set back to Recipe has no batch until a dish is chosen for it.
     */
    public WeeklyMenu withDecision(LocalDate date, DayDecision decision) {
        MenuDay current = day(date);
        var markers = decision == DayDecision.RECIPE ? Set.of(MenuDay.Marker.NO_SUGGESTION) : Set.<MenuDay.Marker>of();
        return new WeeklyMenu(start, end,
                replaceDay(new MenuDay(date, current.dayType(), decision, current.eaters(), markers)),
                withoutDay(batches, date));
    }

    public WeeklyMenu withEaters(LocalDate date, int eaters) {
        if (eaters < 0) {
            throw new IllegalArgumentException("eaters cannot be negative");
        }
        MenuDay current = day(date);
        return new WeeklyMenu(start, end,
                replaceDay(new MenuDay(date, current.dayType(), current.decision(), eaters, current.markers())), batches);
    }

    private List<MenuDay> replaceDay(MenuDay replacement) {
        return replaceDay(days, replacement);
    }

    private static List<MenuDay> replaceDay(List<MenuDay> days, MenuDay replacement) {
        return days.stream().map(d -> d.date().equals(replacement.date()) ? replacement : d).toList();
    }

    private static List<Batch> withoutDay(List<Batch> batches, LocalDate date) {
        var result = new ArrayList<Batch>();
        for (Batch batch : batches) {
            var remaining = batch.days().stream().filter(d -> !d.equals(date)).toList();
            if (!remaining.isEmpty()) {
                result.add(remaining.size() == batch.days().size() ? batch : new Batch(batch.recipe(), remaining));
            }
        }
        return result;
    }
}
