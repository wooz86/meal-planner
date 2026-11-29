package mealplanner.menu;

import mealplanner.recipes.Recipe;
import mealplanner.recipes.RecipeRepository;
import mealplanner.schedule.DayType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Array;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class MenuRepository {

    private final JdbcClient db;
    private final RecipeRepository recipes;

    MenuRepository(JdbcClient db, RecipeRepository recipes) {
        this.db = db;
        this.recipes = recipes;
    }

    /** Saves a proposal, replacing any earlier proposal for the same period. */
    @Transactional
    public StoredMenu saveProposal(WeeklyMenu menu) {
        boolean accepted = db.sql("select count(*) from weekly_menu where start_date = ? and status = 'ACCEPTED'")
                .param(menu.start()).query(Integer.class).single() > 0;
        if (accepted) {
            throw new MenuAlreadyAcceptedException();
        }
        db.sql("delete from weekly_menu where start_date = ? and status = 'PROPOSAL'").param(menu.start()).update();
        long id = db.sql("insert into weekly_menu (start_date, end_date, status) values (?, ?, 'PROPOSAL') returning id")
                .params(menu.start(), menu.end()).query(Long.class).single();
        writeContents(id, menu);
        return find(id).orElseThrow();
    }

    /** Replaces the days and batches of a stored menu, keeping its identity and status. */
    @Transactional
    public StoredMenu update(long id, WeeklyMenu menu) {
        db.sql("delete from menu_day where menu_id = ?").param(id).update();
        db.sql("delete from menu_batch where menu_id = ?").param(id).update();
        writeContents(id, menu);
        return find(id).orElseThrow();
    }

    public Optional<StoredMenu> find(long id) {
        return db.sql("select id, status, start_date, end_date from weekly_menu where id = ?").param(id)
                .query((rs, n) -> new Object[]{rs.getLong(1), MenuStatus.valueOf(rs.getString(2)),
                        rs.getObject(3, LocalDate.class), rs.getObject(4, LocalDate.class)})
                .optional()
                .map(row -> new StoredMenu((long) row[0], (MenuStatus) row[1], loadContents((long) row[0], (LocalDate) row[2], (LocalDate) row[3])));
    }

    public enum AcceptedHow { MANUAL, AUTOMATIC }

    public void accept(long id, AcceptedHow how, java.time.Instant at) {
        db.sql("update weekly_menu set status = 'ACCEPTED', accepted_how = ?, accepted_at = ? where id = ? and status = 'PROPOSAL'")
                .params(how.name(), java.sql.Timestamp.from(at), id).update();
    }

    /** Proposals whose shopping day (first day) is before {@code today}, so they are due to be accepted. */
    public List<Long> proposalsStartedBefore(LocalDate today) {
        return db.sql("select id from weekly_menu where status = 'PROPOSAL' and start_date < ?").param(today).query(Long.class).list();
    }

    /** The latest accepted menu that ended before {@code start}. */
    public Optional<StoredMenu> previousAccepted(LocalDate start) {
        return db.sql("select id from weekly_menu where status = 'ACCEPTED' and end_date < ? order by end_date desc limit 1")
                .param(start).query(Long.class).optional().flatMap(this::find);
    }

    public Optional<StoredMenu> findCovering(LocalDate date) {
        return db.sql("select id from weekly_menu where start_date <= ? and end_date >= ? order by start_date desc limit 1")
                .params(date, date).query(Long.class).optional().flatMap(this::find);
    }

    private void writeContents(long id, WeeklyMenu menu) {
        Map<Batch, Integer> positions = new HashMap<>();
        for (int i = 0; i < menu.batches().size(); i++) {
            Batch batch = menu.batches().get(i);
            positions.put(batch, i);
            db.sql("insert into menu_batch (menu_id, position, recipe_id) values (?, ?, ?)").params(id, i, batch.recipe().id()).update();
        }
        for (MenuDay day : menu.days()) {
            Integer position = menu.batchOn(day.date()).map(positions::get).orElse(null);
            db.sql("""
                            insert into menu_day (menu_id, date, day_type, decision, eaters, batch_position, markers)
                            values (?, ?, ?, ?, ?, ?, ?)""")
                    .params(id, day.date(), day.dayType().name(), day.decision().name(), day.eaters(), position,
                            day.markers().stream().map(Enum::name).sorted().toArray(String[]::new))
                    .update();
        }
    }

    private WeeklyMenu loadContents(long id, LocalDate start, LocalDate end) {
        Map<Integer, Recipe> batchRecipes = new HashMap<>();
        db.sql("select position, recipe_id from menu_batch where menu_id = ? order by position").param(id)
                .query((rs, n) -> Map.entry(rs.getInt(1), rs.getLong(2))).list()
                .forEach(e -> batchRecipes.put(e.getKey(), recipes.find(e.getValue()).orElseThrow()));

        Map<Integer, List<LocalDate>> batchDays = new HashMap<>();
        List<MenuDay> days = db.sql("""
                        select date, day_type, decision, eaters, batch_position, markers
                        from menu_day where menu_id = ? order by date""").param(id)
                .query((rs, n) -> {
                    LocalDate date = rs.getObject("date", LocalDate.class);
                    Integer position = (Integer) rs.getObject("batch_position");
                    if (position != null) {
                        batchDays.computeIfAbsent(position, p -> new ArrayList<>()).add(date);
                    }
                    return new MenuDay(date, DayType.valueOf(rs.getString("day_type")), DayDecision.valueOf(rs.getString("decision")),
                            rs.getInt("eaters"), markers(rs.getArray("markers")));
                })
                .list();

        List<Batch> batches = batchRecipes.keySet().stream().sorted()
                .filter(batchDays::containsKey)
                .map(p -> new Batch(batchRecipes.get(p), batchDays.get(p)))
                .toList();
        return new WeeklyMenu(start, end, days, batches);
    }

    private static Set<MenuDay.Marker> markers(Array array) throws SQLException {
        return Arrays.stream((String[]) array.getArray()).map(MenuDay.Marker::valueOf).collect(Collectors.toSet());
    }
}
