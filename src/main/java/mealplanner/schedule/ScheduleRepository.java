package mealplanner.schedule;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Repository
public class ScheduleRepository {

    private final JdbcClient db;

    ScheduleRepository(JdbcClient db) {
        this.db = db;
    }

    public void save(CustodyPattern pattern) {
        db.sql("""
                        insert into custody_pattern (blocks, start_date, effective_from, shopping_preferred, shopping_fallback)
                        values (:blocks, :start, :from, :preferred, :fallback)
                        on conflict (effective_from) do update set
                            blocks = excluded.blocks, start_date = excluded.start_date,
                            shopping_preferred = excluded.shopping_preferred, shopping_fallback = excluded.shopping_fallback""")
                .param("blocks", pattern.blocks().toArray(Integer[]::new))
                .param("start", pattern.startDate())
                .param("from", pattern.effectiveFrom())
                .param("preferred", pattern.shoppingRule().preferred().name())
                .param("fallback", pattern.shoppingRule().fallback().name())
                .update();
    }

    /** The household's schedule, or empty when no custody pattern has been saved yet. */
    public Optional<HouseholdSchedule> load() {
        List<CustodyPattern> patterns = db.sql("""
                        select blocks, start_date, effective_from, shopping_preferred, shopping_fallback
                        from custody_pattern order by effective_from""")
                .query((rs, n) -> new CustodyPattern(
                        blocks(rs.getArray("blocks")),
                        rs.getObject("start_date", java.time.LocalDate.class),
                        rs.getObject("effective_from", java.time.LocalDate.class),
                        new ShoppingRule(DayOfWeek.valueOf(rs.getString("shopping_preferred")),
                                DayOfWeek.valueOf(rs.getString("shopping_fallback")))))
                .list();
        if (patterns.isEmpty()) {
            return Optional.empty();
        }
        var schedule = HouseholdSchedule.of(patterns.getFirst());
        for (CustodyPattern later : patterns.subList(1, patterns.size())) {
            schedule = schedule.withPattern(later);
        }
        for (var override : db.sql("select date, day_type from day_override")
                .query((rs, n) -> new ScheduleDay(rs.getObject(1, LocalDate.class), DayType.valueOf(rs.getString(2)))).list()) {
            schedule = schedule.withOverride(override.date(), override.dayType());
        }
        for (var move : db.sql("select original, moved from moved_shopping_day")
                .query((rs, n) -> new LocalDate[]{rs.getObject(1, LocalDate.class), rs.getObject(2, LocalDate.class)}).list()) {
            schedule = schedule.withMovedShoppingDay(move[0], move[1]);
        }
        return Optional.of(schedule);
    }

    public void override(LocalDate date, DayType dayType) {
        db.sql("""
                        insert into day_override (date, day_type) values (?, ?)
                        on conflict (date) do update set day_type = excluded.day_type""")
                .params(date, dayType.name()).update();
    }

    public void removeOverride(LocalDate date) {
        db.sql("delete from day_override where date = ?").param(date).update();
    }

    public java.util.Set<LocalDate> preschoolFreeDays() {
        return java.util.Set.copyOf(db.sql("select date from preschool_free_day").query(LocalDate.class).list());
    }

    public void addPreschoolFreeDay(LocalDate date) {
        db.sql("insert into preschool_free_day (date) values (?) on conflict do nothing").param(date).update();
    }

    public void removePreschoolFreeDay(LocalDate date) {
        db.sql("delete from preschool_free_day where date = ?").param(date).update();
    }

    public void moveShoppingDay(LocalDate original, LocalDate moved) {
        db.sql("""
                        insert into moved_shopping_day (original, moved) values (?, ?)
                        on conflict (original) do update set moved = excluded.moved""")
                .params(original, moved).update();
    }

    private static List<Integer> blocks(Array array) throws SQLException {
        return Arrays.asList((Integer[]) array.getArray());
    }
}
