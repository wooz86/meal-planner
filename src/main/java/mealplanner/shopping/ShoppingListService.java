package mealplanner.shopping;

import mealplanner.menu.MenuRepository;
import mealplanner.schedule.MenuPeriod;
import mealplanner.schedule.NoScheduleException;
import mealplanner.schedule.ScheduleRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The shared shopping list of a weekly menu: always computed from the menu as it is now, merged with the
 * tick state stored on the server. A ticked line is one the household already has at home, so it is left out
 * when the list is exported. Ticks are remembered per item and unit, so a line the menu stops needing leaves
 * the list and comes back ticked if the menu needs it again.
 */
@Service
public class ShoppingListService {

    private final MenuRepository menus;
    private final ScheduleRepository schedules;
    private final JdbcClient db;
    private final Clock clock;

    ShoppingListService(MenuRepository menus, ScheduleRepository schedules, JdbcClient db, Clock clock) {
        this.menus = menus;
        this.schedules = schedules;
        this.db = db;
        this.clock = clock;
    }

    public record Line(String item, BigDecimal quantity, String unit, boolean ticked) {
    }

    public Optional<List<Line>> lines(long menuId) {
        return menus.find(menuId).map(stored -> {
            Set<String> ticked = ticks(menuId);
            return ShoppingList.of(stored.menu()).lines().stream()
                    .map(l -> new Line(l.item(), l.quantity(), l.unit(), ticked.contains(key(l.item(), l.unit()))))
                    .sorted(Comparator.comparing(Line::item).thenComparing(l -> Objects.toString(l.unit(), "")))
                    .toList();
        });
    }

    /** The lines still to buy as plain text, one line per item: for Apple Reminders or a grocery chain's app. */
    public Optional<String> export(long menuId) {
        return lines(menuId).map(lines -> lines.stream()
                .filter(line -> !line.ticked())
                .map(line -> Stream.of(line.item(), line.quantity() == null ? null : line.quantity().toPlainString(), line.unit())
                        .filter(Objects::nonNull).collect(Collectors.joining(" ")) + "\n")
                .collect(Collectors.joining()));
    }

    /**
     * The export for the next shopping trip: today's on a shopping day, otherwise the one on the next shopping day.
     * Empty when that weekly menu has not been made yet.
     */
    public Optional<String> exportForNextShoppingTrip() {
        LocalDate today = LocalDate.now(clock);
        MenuPeriod current = schedules.load().orElseThrow(NoScheduleException::new).menuPeriod(today);
        LocalDate shoppingDay = current.start().equals(today) ? today : current.end().plusDays(1);
        return menus.findCovering(shoppingDay)
                .filter(stored -> stored.menu().start().equals(shoppingDay))
                .flatMap(stored -> export(stored.id()));
    }

    /** Ticks a line of the current list: the household already has it at home. */
    public boolean tick(long menuId, String item, String unit) {
        boolean onTheList = menus.find(menuId).stream()
                .flatMap(stored -> ShoppingList.of(stored.menu()).lines().stream())
                .anyMatch(l -> l.item().equals(item) && Objects.equals(l.unit(), unit));
        if (!onTheList) {
            return false;
        }
        db.sql("insert into shopping_tick (menu_id, item, unit) values (?, ?, ?) on conflict do nothing")
                .params(menuId, item, unit == null ? "" : unit).update();
        return true;
    }

    public void untick(long menuId, String item, String unit) {
        db.sql("delete from shopping_tick where menu_id = ? and item = ? and unit = ?")
                .params(menuId, item, unit == null ? "" : unit).update();
    }

    private Set<String> ticks(long menuId) {
        return Set.copyOf(db.sql("select item, unit from shopping_tick where menu_id = ?").param(menuId)
                .query((rs, n) -> key(rs.getString(1), rs.getString(2).isEmpty() ? null : rs.getString(2)))
                .list());
    }

    private static String key(String item, String unit) {
        return item + "\u0000" + Objects.toString(unit, "");
    }
}
