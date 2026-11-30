package mealplanner.dashboard;

import mealplanner.menu.DayDecision;
import mealplanner.menu.MenuRepository;
import mealplanner.menu.StoredMenu;
import mealplanner.schedule.DayType;
import mealplanner.schedule.HouseholdSchedule;
import mealplanner.schedule.ScheduleRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

/**
 * A compact read of today's and tomorrow's dinner for Home Assistant. The summary fits a Home Assistant sensor
 * state (at most 255 characters); the details are separate fields for attributes. "Today" is the household's
 * date, from the clock in the household's time zone.
 */
@RestController
class DashboardController {

    static final int MAX_SUMMARY = 255;

    private final MenuRepository menus;
    private final ScheduleRepository schedules;
    private final Clock clock;

    DashboardController(MenuRepository menus, ScheduleRepository schedules, Clock clock) {
        this.menus = menus;
        this.schedules = schedules;
        this.clock = clock;
    }

    record Dinner(LocalDate date, DayDecision decision, String recipeName, DayType dayType, boolean cookingDay) {
    }

    record Dashboard(String summary, Dinner today, Dinner tomorrow, String menuStatus) {
    }

    @GetMapping("/api/dashboard/today")
    Dashboard today() {
        LocalDate today = LocalDate.now(clock);
        Optional<HouseholdSchedule> schedule = schedules.load();
        Dinner todays = dinner(today, schedule);
        Dinner tomorrows = dinner(today.plusDays(1), schedule);
        String status = menus.findCovering(today).map(m -> m.status().name()).orElse("NONE");
        return new Dashboard(summary(todays, tomorrows), todays, tomorrows, status);
    }

    private Dinner dinner(LocalDate date, Optional<HouseholdSchedule> schedule) {
        DayType dayType = schedule.map(s -> s.dayType(date)).orElse(null);
        Optional<StoredMenu> menu = menus.findCovering(date);
        if (menu.isEmpty()) {
            return new Dinner(date, null, null, dayType, false);
        }
        var day = menu.get().menu().day(date);
        var batch = menu.get().menu().batchOn(date);
        return new Dinner(date, day.decision(), batch.map(b -> b.recipe().name()).orElse(null), day.dayType(),
                batch.map(b -> b.cookingDay().equals(date)).orElse(false));
    }

    static String summary(Dinner today, Dinner tomorrow) {
        String text = "Today: " + describe(today) + (today.cookingDay() ? " (cook today)" : "") + ". Tomorrow: " + describe(tomorrow) + ".";
        return text.length() <= MAX_SUMMARY ? text : text.substring(0, MAX_SUMMARY - 1) + "…";
    }

    private static String describe(Dinner dinner) {
        if (dinner.decision() == null) {
            return "no menu";
        }
        return switch (dinner.decision()) {
            case RECIPE -> dinner.recipeName() != null ? dinner.recipeName() : "no recipe chosen";
            case LEFTOVERS_DAY -> "leftovers day";
            case NO_DINNER -> "no dinner";
        };
    }
}
