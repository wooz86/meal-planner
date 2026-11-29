package mealplanner.schedule;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.SQLException;
import java.time.DayOfWeek;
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
        return patterns.isEmpty() ? Optional.empty() : Optional.of(HouseholdSchedule.of(patterns.getFirst()));
    }

    private static List<Integer> blocks(Array array) throws SQLException {
        return Arrays.asList((Integer[]) array.getArray());
    }
}
