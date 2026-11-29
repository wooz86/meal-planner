package mealplanner.menu;

/** A weekly menu as kept by the household. */
public record StoredMenu(long id, MenuStatus status, WeeklyMenu menu) {
}
