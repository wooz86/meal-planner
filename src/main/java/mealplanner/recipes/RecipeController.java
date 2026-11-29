package mealplanner.recipes;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/recipes")
class RecipeController {

    private final RecipeRepository recipes;

    RecipeController(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    @PostMapping
    ResponseEntity<Recipe> create(@Valid @RequestBody NewRecipe recipe) {
        long id = recipes.create(recipe);
        return ResponseEntity.created(URI.create("/api/recipes/" + id)).body(recipes.find(id).orElseThrow());
    }

    @GetMapping("/{id}")
    ResponseEntity<Recipe> get(@PathVariable long id) {
        return ResponseEntity.of(recipes.find(id));
    }

    @GetMapping
    List<Recipe> list() {
        return recipes.findAll();
    }
}
