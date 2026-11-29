package mealplanner.schedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * The household's child-day schedule (barndagsschema) and everything derived from it: day types,
 * shopping days (inköpsdagar) and the menu periods between them.
 *
 * <p>A date is governed by the custody pattern with the latest effective date on or before it. A day
 * override (överstyrning) wins over the pattern. A manually moved shopping day wins over the shopping rule.
 */
public final class HouseholdSchedule {

    /** How far around a date to look for shopping days. Shopping happens at least once every two weeks. */
    private static final int SEARCH_DAYS = 21;

    private final List<CustodyPattern> patterns;
    private final Map<LocalDate, DayType> overrides;
    private final Map<LocalDate, LocalDate> movedShoppingDays;

    private HouseholdSchedule(List<CustodyPattern> patterns, Map<LocalDate, DayType> overrides,
                              Map<LocalDate, LocalDate> movedShoppingDays) {
        if (patterns.isEmpty()) {
            throw new IllegalArgumentException("a schedule needs at least one custody pattern");
        }
        this.patterns = patterns.stream().sorted(Comparator.comparing(CustodyPattern::effectiveFrom)).toList();
        this.overrides = Map.copyOf(overrides);
        this.movedShoppingDays = Map.copyOf(movedShoppingDays);
    }

    public static HouseholdSchedule of(CustodyPattern pattern) {
        return new HouseholdSchedule(List.of(pattern), Map.of(), Map.of());
    }

    public HouseholdSchedule withPattern(CustodyPattern pattern) {
        var all = new ArrayList<>(patterns.stream().filter(p -> !p.effectiveFrom().equals(pattern.effectiveFrom())).toList());
        all.add(pattern);
        return new HouseholdSchedule(all, overrides, movedShoppingDays);
    }

    public HouseholdSchedule withOverride(LocalDate date, DayType dayType) {
        var all = new HashMap<>(overrides);
        all.put(date, dayType);
        return new HouseholdSchedule(patterns, all, movedShoppingDays);
    }

    /** Moves the shopping day that the rules would put on {@code original} to {@code moved}, for that week only. */
    public HouseholdSchedule withMovedShoppingDay(LocalDate original, LocalDate moved) {
        var moves = new HashMap<>(movedShoppingDays);
        moves.put(original, moved);
        return new HouseholdSchedule(patterns, overrides, moves);
    }

    public DayType dayType(LocalDate date) {
        DayType overridden = overrides.get(date);
        return overridden != null ? overridden : patternAt(date).dayType(date);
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

    private CustodyPattern patternAt(LocalDate date) {
        CustodyPattern current = patterns.getFirst();
        for (CustodyPattern pattern : patterns) {
            if (!pattern.effectiveFrom().isAfter(date)) {
                current = pattern;
            }
        }
        return current;
    }

    private TreeSet<LocalDate> shoppingDaysAround(LocalDate date) {
        var days = new TreeSet<LocalDate>();
        date.minusDays(SEARCH_DAYS).datesUntil(date.plusDays(SEARCH_DAYS + 1))
                .filter(d -> d.getDayOfWeek() == patternAt(d).shoppingRule().preferred())
                .map(this::shoppingDayForWeekOf)
                .forEach(days::add);
        return days;
    }

    /** The preferred day if it is child-free, otherwise the first fallback day after it; a manual move wins. */
    private LocalDate shoppingDayForWeekOf(LocalDate preferredDate) {
        LocalDate byRule = preferredDate;
        if (dayType(preferredDate) == DayType.CHILD_DAY) {
            var fallback = patternAt(preferredDate).shoppingRule().fallback();
            byRule = preferredDate.plusDays(1);
            while (byRule.getDayOfWeek() != fallback) {
                byRule = byRule.plusDays(1);
            }
        }
        return movedShoppingDays.getOrDefault(byRule, byRule);
    }
}
