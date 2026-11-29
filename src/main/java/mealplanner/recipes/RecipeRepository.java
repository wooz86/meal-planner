package mealplanner.recipes;

import mealplanner.recipes.Recipe.Ingredient;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

@Repository
public class RecipeRepository {

    private final JdbcClient db;

    RecipeRepository(JdbcClient db) {
        this.db = db;
    }

    @Transactional
    public long create(NewRecipe recipe) {
        long id = db.sql("""
                        insert into recipe (name, category, servings, servings_defaulted, total_time_min, instructions)
                        values (:name, :category, :servings, :defaulted, :time, :instructions)
                        returning id""")
                .param("name", recipe.name())
                .param("category", recipe.category() == null ? null : recipe.category().code())
                .param("servings", recipe.servingsOrDefault())
                .param("defaulted", recipe.servings() == null)
                .param("time", recipe.totalTimeMin())
                .param("instructions", recipe.instructions() == null ? "" : recipe.instructions())
                .query(Long.class).single();
        for (String tag : new HashSet<>(recipe.tags())) {
            db.sql("insert into recipe_tag (recipe_id, tag) values (?, ?)").params(id, tag).update();
        }
        int position = 0;
        for (Ingredient ingredient : recipe.ingredientList()) {
            db.sql("""
                            insert into ingredient (recipe_id, position, item_id, quantity, unit, note)
                            values (?, ?, ?, ?, ?, ?)""")
                    .params(id, position++, itemId(ingredient.item()), ingredient.quantity(), ingredient.unit(), ingredient.note())
                    .update();
        }
        return id;
    }

    public Optional<Recipe> find(long id) {
        return db.sql("select id from recipe where id = ?").param(id).query(Long.class).optional().map(this::load);
    }

    public List<Recipe> findAll() {
        return db.sql("select id from recipe order by id").query(Long.class).list().stream().map(this::load).toList();
    }

    private Recipe load(long id) {
        var tags = new HashSet<>(db.sql("select tag from recipe_tag where recipe_id = ?").param(id).query(String.class).list());
        var ingredients = db.sql("""
                        select i.name, g.quantity, g.unit, g.note
                        from ingredient g join item i on i.id = g.item_id
                        where g.recipe_id = ? order by g.position""")
                .param(id)
                .query((rs, n) -> new Ingredient(rs.getString(1), stripped(rs.getBigDecimal(2)), rs.getString(3), rs.getString(4)))
                .list();
        return db.sql("select id, name, category, servings, servings_defaulted, total_time_min, instructions from recipe where id = ?")
                .param(id)
                .query((rs, n) -> new Recipe(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("category") == null ? null : Category.fromCode(rs.getString("category")),
                        rs.getInt("servings"),
                        rs.getBoolean("servings_defaulted"),
                        (Integer) rs.getObject("total_time_min"),
                        tags,
                        ingredients,
                        rs.getString("instructions")))
                .single();
    }

    /** Items are registered by name; the same name always means the same item. */
    private long itemId(String name) {
        return db.sql("""
                        insert into item (name) values (?)
                        on conflict (name) do update set name = excluded.name
                        returning id""")
                .param(name.trim())
                .query(Long.class).single();
    }

    private static BigDecimal stripped(BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros();
    }
}
