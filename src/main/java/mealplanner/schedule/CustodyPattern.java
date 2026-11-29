package mealplanner.schedule;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Custody pattern (vårdnadsmönster): a repeating sequence of blocks of alternating day type, such as
 * 2-2-3 or 7-7. The first block, starting on {@code startDate}, is child days. The pattern applies from
 * {@code effectiveFrom} until a later pattern takes over.
 */
public record CustodyPattern(List<Integer> blocks, LocalDate startDate, LocalDate effectiveFrom, ShoppingRule shoppingRule) {

    public CustodyPattern {
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom");
        Objects.requireNonNull(shoppingRule, "shoppingRule");
        blocks = List.copyOf(blocks);
        if (blocks.isEmpty() || blocks.stream().anyMatch(b -> b == null || b < 1)) {
            throw new IllegalArgumentException("a custody pattern needs at least one block, each at least one day long");
        }
    }

    public static CustodyPattern of(List<Integer> blocks, LocalDate startDate, ShoppingRule shoppingRule) {
        return new CustodyPattern(blocks, startDate, startDate, shoppingRule);
    }

    DayType dayType(LocalDate date) {
        List<DayType> cycle = cycle();
        long offset = ChronoUnit.DAYS.between(startDate, date);
        return cycle.get((int) Math.floorMod(offset, cycle.size()));
    }

    /** One full cycle of day types. With an odd number of blocks the types only repeat after two passes. */
    private List<DayType> cycle() {
        int passes = blocks.size() % 2 == 0 ? 1 : 2;
        List<DayType> days = new ArrayList<>();
        DayType type = DayType.CHILD_DAY;
        for (int pass = 0; pass < passes; pass++) {
            for (int length : blocks) {
                for (int i = 0; i < length; i++) {
                    days.add(type);
                }
                type = type == DayType.CHILD_DAY ? DayType.CHILD_FREE : DayType.CHILD_DAY;
            }
        }
        return days;
    }
}
