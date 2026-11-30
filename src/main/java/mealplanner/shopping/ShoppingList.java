package mealplanner.shopping;

import mealplanner.menu.Batch;
import mealplanner.menu.WeeklyMenu;
import mealplanner.recipes.Recipe.Ingredient;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Shopping list: the ingredients the weekly menu's batches need, merged per item. Each batch's
 * ingredients are scaled by the portions it covers (eaters summed over its days) divided by the recipe's
 * serving count. Metric weights and volumes are converted so they add up; amounts in other units, such as
 * pieces, stay on lines of their own.
 *
 * <p>Spoon measures are accepted in English (tbsp, tsp, pinch) and, because the household's recipe library is
 * written in Swedish, also as the Swedish abbreviations msk, tsk and krm.
 */
public record ShoppingList(List<ShoppingLine> lines) {

    private static final Map<String, Conversion> METRIC = Map.ofEntries(
            Map.entry("g", new Conversion("g", 1)), Map.entry("hg", new Conversion("g", 100)), Map.entry("kg", new Conversion("g", 1000)),
            Map.entry("ml", new Conversion("ml", 1)), Map.entry("cl", new Conversion("ml", 10)), Map.entry("dl", new Conversion("ml", 100)),
            Map.entry("l", new Conversion("ml", 1000)),
            Map.entry("tbsp", new Conversion("ml", 15)), Map.entry("tsp", new Conversion("ml", 5)), Map.entry("pinch", new Conversion("ml", 1)),
            Map.entry("msk", new Conversion("ml", 15)), Map.entry("tsk", new Conversion("ml", 5)), Map.entry("krm", new Conversion("ml", 1)));

    public ShoppingList {
        lines = List.copyOf(lines);
    }

    public static ShoppingList of(WeeklyMenu menu) {
        Map<Key, BigDecimal> totals = new LinkedHashMap<>();
        for (Batch batch : menu.batches()) {
            int portions = batch.days().stream().mapToInt(d -> menu.day(d).eaters()).sum();
            BigDecimal scale = BigDecimal.valueOf(portions).divide(BigDecimal.valueOf(batch.recipe().servings()), MathContext.DECIMAL64);
            for (Ingredient ingredient : batch.recipe().ingredients()) {
                add(totals, ingredient, scale);
            }
        }
        return new ShoppingList(totals.entrySet().stream()
                .map(e -> new ShoppingLine(e.getKey().item(), normalised(e.getValue()), e.getKey().unit()))
                .sorted(Comparator.comparing(ShoppingLine::item).thenComparing(l -> Objects.toString(l.unit(), "")))
                .toList());
    }

    private static void add(Map<Key, BigDecimal> totals, Ingredient ingredient, BigDecimal scale) {
        String item = ingredient.item().trim();
        if (ingredient.quantity() == null) {
            totals.putIfAbsent(new Key(item, null), null);
            return;
        }
        String unit = ingredient.unit() == null ? null : ingredient.unit().trim().toLowerCase(Locale.ROOT);
        Conversion conversion = unit == null ? null : METRIC.get(unit);
        String canonicalUnit = conversion == null ? unit : conversion.unit();
        BigDecimal amount = ingredient.quantity().multiply(scale);
        if (conversion != null) {
            amount = amount.multiply(BigDecimal.valueOf(conversion.factor()));
        }
        totals.merge(new Key(item, canonicalUnit), amount, (a, b) -> a == null ? b : a.add(b));
    }

    private static BigDecimal normalised(BigDecimal amount) {
        if (amount == null) {
            return null;
        }
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return rounded.scale() < 0 ? rounded.setScale(0) : rounded;
    }

    private record Key(String item, String unit) {
    }

    private record Conversion(String unit, int factor) {
    }
}
