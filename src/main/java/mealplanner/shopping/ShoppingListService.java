package mealplanner.shopping;

import mealplanner.menu.MenuRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The shared shopping list of a weekly menu: always computed from the menu as it is now, merged with the
 * tick state stored on the server. A ticked line is one the household already has at home, so it is left out
 * when the list is exported. Ticks are remembered per item and unit, so a line the menu stops needing leaves
 * the list and comes back ticked if the menu needs it again.
 */
@Service
public class ShoppingListService {

    private final MenuRepository menus;
    private final JdbcClient db;

    ShoppingListService(MenuRepository menus, JdbcClient db) {
        this.menus = menus;
        this.db = db;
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
