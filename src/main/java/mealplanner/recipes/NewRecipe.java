package mealplanner.recipes;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import mealplanner.recipes.Recipe.Ingredient;

import java.util.List;
import java.util.Set;

/** A recipe as submitted by a person or the import. */
public record NewRecipe(
        @NotBlank String name,
        Category category,
        @Positive Integer servings,
        @PositiveOrZero Integer totalTimeMin,
        Set<@NotBlank String> tags,
        List<@Valid @NotNull IngredientLine> ingredients,
        String instructions) {

    public NewRecipe {
        tags = tags == null ? Set.of() : Set.copyOf(tags);
        ingredients = ingredients == null ? List.of() : List.copyOf(ingredients);
    }

    int servingsOrDefault() {
        return servings == null ? Recipe.DEFAULT_SERVINGS : servings;
    }

    @AssertTrue(message = "a main course needs a category")
    boolean isCategorisedIfMainCourse() {
        return !tags.contains(Tags.MAIN_COURSE) || category != null;
    }

    public record IngredientLine(@NotBlank String item, @Positive java.math.BigDecimal quantity, String unit, String note) {
        Ingredient toIngredient() {
            return new Ingredient(item, quantity, unit, note);
        }
    }

    List<Ingredient> ingredientList() {
        return ingredients.stream().map(IngredientLine::toIngredient).toList();
    }
}
