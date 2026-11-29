package mealplanner.menu;

import mealplanner.schedule.DayType;

import java.time.LocalDate;
import java.util.Set;

/**
 * Menu day (menydag): one day of a weekly menu with exactly one day decision.
 *
 * @param eaters  how many eat dinner at home that day (ätande)
 * @param markers notes for the person reading the menu, such as a recipe repeated from last week
 */
public record MenuDay(LocalDate date, DayType dayType, DayDecision decision, int eaters, Set<Marker> markers) {

    public MenuDay {
        markers = Set.copyOf(markers);
    }

    public enum Marker {
        /** No recipe in the library fits this day; someone has to pick one. */
        NO_SUGGESTION,
        /** The recipe was in the previous accepted menu: the cooldown gave way because nothing else fitted. */
        REPEATED_FROM_LAST_WEEK
    }
}
