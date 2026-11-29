package mealplanner.menu;

import mealplanner.recipes.Category;
import mealplanner.recipes.Recipe;
import mealplanner.recipes.Tags;
import mealplanner.schedule.CustodyPattern;
import mealplanner.schedule.HouseholdSchedule;
import mealplanner.schedule.ShoppingRule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

/** Test data in the domain's own terms. */
final class Fixtures {

    /** 2-2-3 starting Monday 30 Nov 2026 with the children at home. */
    static final HouseholdSchedule TWO_TWO_THREE = HouseholdSchedule.of(CustodyPattern.of(
            List.of(2, 2, 3), LocalDate.of(2026, 11, 30), new ShoppingRule(DayOfWeek.SUNDAY, DayOfWeek.MONDAY)));

    /** Mon 7 – Sat 12 Dec: one weekday block Wed–Thu. */
    static final LocalDate SHORT_MENU = LocalDate.of(2026, 12, 7);
    /** Sun 13 – Sun 20 Dec: a weekday block Mon–Tue and a weekend block Fri–Sun. */
    static final LocalDate LONG_MENU = LocalDate.of(2026, 12, 13);

    private static final AtomicLong ids = new AtomicLong();

    static Recipe recipe(String name, Category category, String... tags) {
        var all = Stream.concat(Stream.of(Tags.MAIN_COURSE), Stream.of(tags)).collect(java.util.stream.Collectors.toSet());
        return new Recipe(ids.incrementAndGet(), name, category, 4, false, 30, Set.copyOf(all), List.of(), "");
    }

    static Recipe childStew(String name, Category category, String... tags) {
        return recipe(name, category, Stream.concat(Stream.of(Tags.CHILD_FRIENDLY, Tags.KEEPS), Stream.of(tags)).toArray(String[]::new));
    }

    static Recipe lightStew(String name, Category category, String... tags) {
        return recipe(name, category, Stream.concat(Stream.of(Tags.LIGHT, Tags.KEEPS), Stream.of(tags)).toArray(String[]::new));
    }

    private Fixtures() {
    }
}
