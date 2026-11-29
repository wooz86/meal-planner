package mealplanner.shopping;

import mealplanner.menu.MenuRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The shared shopping list of a weekly menu: always computed from the menu as it is now, merged with the
 * tick state stored on the server. A ticked line stays on the list even when the menu no longer needs it.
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
            Map<String, ShoppingLine> ticked = ticks(menuId);
            var lines = new ArrayList<Line>();
            var current = new LinkedHashMap<String, ShoppingLine>();
            ShoppingList.of(stored.menu()).lines().forEach(l -> current.put(key(l.item(), l.unit()), l));
            current.forEach((key, l) -> lines.add(new Line(l.item(), l.quantity(), l.unit(), ticked.containsKey(key))));
            ticked.forEach((key, l) -> {
                if (!current.containsKey(key)) {
                    lines.add(new Line(l.item(), l.quantity(), l.unit(), true));
                }
            });
            lines.sort(Comparator.comparing(Line::item).thenComparing(l -> Objects.toString(l.unit(), "")));
            return lines;
        });
    }

    /** Ticks a line of the current list, remembering the quantity it had. */
    public boolean tick(long menuId, String item, String unit) {
        var line = menus.find(menuId).flatMap(stored -> ShoppingList.of(stored.menu()).lines().stream()
                .filter(l -> l.item().equals(item) && Objects.equals(l.unit(), unit)).findFirst());
        if (line.isEmpty()) {
            return false;
        }
        db.sql("""
                        insert into shopping_tick (menu_id, item, unit, quantity) values (?, ?, ?, ?)
                        on conflict (menu_id, item, unit) do update set quantity = excluded.quantity""")
                .params(menuId, item, unit == null ? "" : unit, line.get().quantity()).update();
        return true;
    }

    public void untick(long menuId, String item, String unit) {
        db.sql("delete from shopping_tick where menu_id = ? and item = ? and unit = ?")
                .params(menuId, item, unit == null ? "" : unit).update();
    }

    private Map<String, ShoppingLine> ticks(long menuId) {
        var ticks = new LinkedHashMap<String, ShoppingLine>();
        db.sql("select item, unit, quantity from shopping_tick where menu_id = ?").param(menuId)
                .query((rs, n) -> new ShoppingLine(rs.getString(1), strip(rs.getBigDecimal(3)), rs.getString(2).isEmpty() ? null : rs.getString(2)))
                .list()
                .forEach(l -> ticks.put(key(l.item(), l.unit()), l));
        return ticks;
    }

    private static String key(String item, String unit) {
        return item + "\u0000" + Objects.toString(unit, "");
    }

    private static BigDecimal strip(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }
}
