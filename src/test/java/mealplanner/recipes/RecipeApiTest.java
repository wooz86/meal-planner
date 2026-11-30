package mealplanner.recipes;

import mealplanner.ApiTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

class RecipeApiTest extends ApiTest {

    @Test
    void a_created_recipe_can_be_read_back_with_its_ingredients_and_tags() {
        var created = http.postForEntity("/api/recipes", Map.of(
                "name", "Dad's fish gratin",
                "category", "fish",
                "servings", 4,
                "totalTimeMin", 45,
                "tags", List.of("main-course", "child-friendly", "keeps"),
                "ingredients", List.of(
                        Map.of("item", "cod fillet", "quantity", 600, "unit", "g"),
                        Map.of("item", "yellow onion", "quantity", 1, "unit", "pcs", "note", "chopped")),
                "instructions", "Heat the oven to 200°C."), Map.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        var id = created.getBody().get("id");

        Map<?, ?> read = http.getForObject("/api/recipes/" + id, Map.class);

        assertThat(read.get("name")).isEqualTo("Dad's fish gratin");
        assertThat(read.get("category")).isEqualTo("fish");
        assertThat(read.get("servings")).isEqualTo(4);
        assertThat(read.get("tags")).asInstanceOf(LIST).containsExactlyInAnyOrder("main-course", "child-friendly", "keeps");
        assertThat((List<?>) read.get("ingredients")).hasSize(2);
        var onion = (Map<?, ?>) ((List<?>) read.get("ingredients")).get(1);
        assertThat(onion.get("item")).isEqualTo("yellow onion");
        assertThat(onion.get("note")).isEqualTo("chopped");
    }

    @Test
    void a_recipe_without_serving_count_gets_four_servings_and_is_flagged() {
        Map<?, ?> created = http.postForObject("/api/recipes", Map.of(
                "name", "Wild rice risotto with beans", "category", "vegetarian", "tags", List.of("main-course")), Map.class);

        assertThat(created.get("servings")).isEqualTo(4);
        assertThat(created.get("servingsDefaulted")).isEqualTo(true);
    }

    @Test
    void a_main_course_without_category_is_rejected() {
        var response = http.postForEntity("/api/recipes", Map.of(
                "name", "Unknown stew", "tags", List.of("main-course")), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void an_unknown_category_is_rejected() {
        var response = http.postForEntity("/api/recipes", Map.of(
                "name", "Game stew", "category", "game", "tags", List.of("main-course")), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void a_recipe_that_does_not_exist_is_not_found() {
        assertThat(http.getForEntity("/api/recipes/999999", Map.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
