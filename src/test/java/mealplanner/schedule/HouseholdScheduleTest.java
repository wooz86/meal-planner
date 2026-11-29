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

    @Test
    void menu_periods_run_from_shopping_day_to_the_day_before_the_next_and_alternate_between_6_and_8_days() {
        var schedule = twoTwoThree();

        // Sunday 6 Dec is a child day, so shopping moves to Monday 7 Dec. Sunday 13 Dec is child-free.
        var shortPeriod = schedule.menuPeriod(LocalDate.of(2026, 12, 9));
        var longPeriod = schedule.menuPeriod(LocalDate.of(2026, 12, 13));

        assertThat(shortPeriod.start()).isEqualTo(LocalDate.of(2026, 12, 7));
        assertThat(shortPeriod.end()).isEqualTo(LocalDate.of(2026, 12, 12));
        assertThat(longPeriod.start()).isEqualTo(LocalDate.of(2026, 12, 13));
        assertThat(longPeriod.end()).isEqualTo(LocalDate.of(2026, 12, 20));
        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 20)).start()).isEqualTo(LocalDate.of(2026, 12, 13));
        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 21)).start()).isEqualTo(LocalDate.of(2026, 12, 21));
    }

    @Test
    void child_day_blocks_are_classified_as_weekday_or_weekend_blocks() {
        var schedule = twoTwoThree();

        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 7)).childDayBlocks()).containsExactly(
                new ChildDayBlock(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 10)));
        var longBlocks = schedule.menuPeriod(LocalDate.of(2026, 12, 13)).childDayBlocks();
        assertThat(longBlocks).containsExactly(
                new ChildDayBlock(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15)),
                new ChildDayBlock(LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 20)));
        assertThat(longBlocks).extracting(ChildDayBlock::isWeekendBlock).containsExactly(false, true);
    }

    @Test
    void an_override_wins_over_the_custody_pattern() {
        var schedule = twoTwoThree().withOverride(LocalDate.of(2026, 12, 2), CHILD_DAY);

        assertThat(schedule.dayTypes(MONDAY, MONDAY.plusDays(3))).containsExactly(CHILD_DAY, CHILD_DAY, CHILD_DAY, CHILD_FREE);
    }

    @Test
    void a_later_custody_pattern_takes_over_from_its_effective_date_and_earlier_dates_keep_the_old_one() {
        // From Monday 4 Jan 2027 the children alternate whole weeks, starting with a week at home.
        var sevenSeven = new CustodyPattern(List.of(7, 7), LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 4), SUNDAY_ELSE_MONDAY);
        var schedule = twoTwoThree().withPattern(sevenSeven);

        assertThat(schedule.dayTypes(MONDAY, MONDAY.plusDays(3))).containsExactly(CHILD_DAY, CHILD_DAY, CHILD_FREE, CHILD_FREE);
        assertThat(schedule.dayTypes(LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 12))).containsExactly(
                CHILD_DAY, CHILD_DAY, CHILD_DAY, CHILD_DAY, CHILD_DAY, CHILD_DAY, CHILD_DAY, CHILD_FREE, CHILD_FREE);
    }

    @Test
    void an_override_on_the_preferred_shopping_day_moves_shopping_to_the_fallback_day() {
        // Sunday 13 Dec is normally child-free; with the children home that day, shopping moves to Monday 14 Dec.
        var schedule = twoTwoThree().withOverride(LocalDate.of(2026, 12, 13), CHILD_DAY);

        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 13)).end()).isEqualTo(LocalDate.of(2026, 12, 13));
        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 14)).start()).isEqualTo(LocalDate.of(2026, 12, 14));
    }

    @Test
    void the_shopping_day_can_be_moved_for_a_single_week() {
        var schedule = twoTwoThree().withMovedShoppingDay(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 12));

        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 12)).start()).isEqualTo(LocalDate.of(2026, 12, 12));
        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 11)).end()).isEqualTo(LocalDate.of(2026, 12, 11));
        assertThat(schedule.menuPeriod(LocalDate.of(2026, 12, 13)).start()).isEqualTo(LocalDate.of(2026, 12, 12));
    }
}
