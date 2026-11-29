package mealplanner.schedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The days a weekly menu covers: from a shopping day up to and including the day before the next one.
 * Under 2-2-3 this alternates between 6 and 8 days.
 */
public record MenuPeriod(LocalDate start, LocalDate end, List<ScheduleDay> days) {

    public MenuPeriod {
        days = List.copyOf(days);
    }

    public List<ChildDayBlock> childDayBlocks() {
        List<ChildDayBlock> blocks = new ArrayList<>();
        LocalDate blockStart = null;
        LocalDate previous = null;
        for (ScheduleDay day : days) {
            if (day.dayType() == DayType.CHILD_DAY) {
                if (blockStart == null) {
                    blockStart = day.date();
                }
                previous = day.date();
            } else if (blockStart != null) {
                blocks.add(new ChildDayBlock(blockStart, previous));
                blockStart = null;
            }
        }
        if (blockStart != null) {
            blocks.add(new ChildDayBlock(blockStart, previous));
        }
        return blocks;
    }
}
