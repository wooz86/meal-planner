package mealplanner.shopping;

import java.math.BigDecimal;

/**
 * One line of the shopping list: an item and how much of it, in a canonical unit (g for weight, ml for volume)
 * or the unit the recipes used for anything else, such as pieces (pcs). Quantity and unit are null for
 * ingredients without an amount, such as "salt and black pepper".
 */
public record ShoppingLine(String item, BigDecimal quantity, String unit) {
}
