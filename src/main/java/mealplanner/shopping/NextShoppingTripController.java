package mealplanner.shopping;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The shopping list for the next shopping trip, without having to know which weekly menu it belongs to. */
@RestController
class NextShoppingTripController {

    private final ShoppingListService shopping;

    NextShoppingTripController(ShoppingListService shopping) {
        this.shopping = shopping;
    }

    @GetMapping(value = "/api/shopping-list/export/next", produces = "text/plain;charset=UTF-8")
    ResponseEntity<String> export() {
        return ResponseEntity.of(shopping.exportForNextShoppingTrip());
    }
}
