package mealplanner.schedule;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * The household's child-day schedule (barndagsschema) and everything derived from it: day types,
 * shopping days (inköpsdagar) and the menu periods between them.
 */
public final class HouseholdSchedule {

    /** How far around a date to look for shopping days. Shopping happens at least once every two weeks. */
    private static final int SEARCH_DAYS = 21;

    private final CustodyPattern pattern;
    private final Map<LocalDate, LocalDate> movedShoppingDays;

    private HouseholdSchedule(CustodyPattern pattern, Map<LocalDate, LocalDate> movedShoppingDays) {
        this.pattern = pattern;
        this.movedShoppingDays = Map.copyOf(movedShoppingDays);
    }

    public static HouseholdSchedule of(CustodyPattern pattern) {
        return new HouseholdSchedule(pattern, Map.of());
    }

    /** Moves the shopping day that the rules would put on {@code original} to {@code moved}, for that week only. */
    public HouseholdSchedule withMovedShoppingDay(LocalDate original, LocalDate moved) {
        var moves = new HashMap<>(movedShoppingDays);
        moves.put(original, moved);
        return new HouseholdSchedule(pattern, moves);
    }

    public DayType dayType(LocalDate date) {
        return pattern.dayType(date);
    }

    /** Day types for each date from {@code from} to {@code to}, both inclusive. */
    public List<DayType> dayTypes(LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1)).map(this::dayType).toList();
    }

    /** The menu period that {@code date} belongs to. */
    public MenuPeriod menuPeriod(LocalDate date) {
        TreeSet<LocalDate> shoppingDays = shoppingDaysAround(date);
        LocalDate start = shoppingDays.floor(date);
        LocalDate end = shoppingDays.higher(date).minusDays(1);
        return new MenuPeriod(start, end, start.datesUntil(end.plusDays(1)).map(d -> new ScheduleDay(d, dayType(d))).toList());
    }

    private TreeSet<LocalDate> shoppingDaysAround(LocalDate date) {
        var days = new TreeSet<LocalDate>();
        date.minusDays(SEARCH_DAYS).datesUntil(date.plusDays(SEARCH_DAYS + 1))
                .filter(d -> d.getDayOfWeek() == pattern.shoppingRule().preferred())
                .map(this::shoppingDayForWeekOf)
                .forEach(days::add);
        return days;
    }

    /** The preferred day if it is child-free, otherwise the first fallback day after it; a manual move wins. */
    private LocalDate shoppingDayForWeekOf(LocalDate preferredDate) {
        LocalDate byRule = preferredDate;
        if (dayType(preferredDate) == DayType.CHILD_DAY) {
            byRule = preferredDate.plusDays(1);
            while (byRule.getDayOfWeek() != pattern.shoppingRule().fallback()) {
                byRule = byRule.plusDays(1);
            }
        }
        return movedShoppingDays.getOrDefault(byRule, byRule);
    }
}
