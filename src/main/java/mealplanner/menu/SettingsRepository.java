package mealplanner.menu;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Stores the household's settings as one JSON document. */
@Repository
public class SettingsRepository {

    private final JdbcClient db;
    private final ObjectMapper json;

    SettingsRepository(JdbcClient db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    public HouseholdSettings load() {
        return db.sql("select settings::text from household_settings where id = 1").query(String.class).optional()
                .map(this::read)
                .orElseGet(HouseholdSettings::defaults);
    }

    public void save(HouseholdSettings settings) {
        db.sql("""
                        insert into household_settings (id, settings) values (1, cast(? as jsonb))
                        on conflict (id) do update set settings = excluded.settings""")
                .param(write(settings)).update();
    }

    private HouseholdSettings read(String document) {
        try {
            return json.readValue(document, HouseholdSettings.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("stored household settings cannot be read", e);
        }
    }

    private String write(HouseholdSettings settings) {
        try {
            return json.writeValueAsString(settings);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
