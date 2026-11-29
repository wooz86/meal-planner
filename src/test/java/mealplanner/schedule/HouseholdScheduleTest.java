package mealplanner.schedule;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import static mealplanner.schedule.DayType.CHILD_DAY;
import static mealplanner.schedule.DayType.CHILD_FREE;
import static org.assertj.core.api.Assertions.assertThat;

class HouseholdScheduleTest {

    // Monday 2026-11-30: the children eat dinner at home Mon–Tue, then away Wed–Thu, home Fri–Sun, and the reverse next week.
    static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    static final ShoppingRule SUNDAY_ELSE_MONDAY = new ShoppingRule(DayOfWeek.SUNDAY, DayOfWeek.MONDAY);

    static HouseholdSchedule twoTwoThree() {
        return HouseholdSchedule.of(CustodyPattern.of(List.of(2, 2, 3), MONDAY, SUNDAY_ELSE_MONDAY));
    }

    @Test
    void a_2_2_3_pattern_alternates_child_days_over_two_weeks() {
        var schedule = twoTwoThree();

        assertThat(schedule.dayTypes(MONDAY, MONDAY.plusDays(13))).containsExactly(
                CHILD_DAY, CHILD_DAY, CHILD_FREE, CHILD_FREE, CHILD_DAY, CHILD_DAY, CHILD_DAY,
                CHILD_FREE, CHILD_FREE, CHILD_DAY, CHILD_DAY, CHILD_FREE, CHILD_FREE, CHILD_FREE);
    }
}
