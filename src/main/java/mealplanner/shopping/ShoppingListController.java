package mealplanner.shopping;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/menus/{menuId}/shopping-list")
class ShoppingListController {

    private final ShoppingListService shopping;

    ShoppingListController(ShoppingListService shopping) {
        this.shopping = shopping;
    }

    record Lines(List<ShoppingListService.Line> lines) {
    }

    record LineRef(String item, String unit) {
    }

    @GetMapping
    ResponseEntity<Lines> get(@PathVariable long menuId) {
        return ResponseEntity.of(shopping.lines(menuId).map(Lines::new));
    }

    /** The lines still to buy, as plain text for Apple Reminders or a grocery chain's app: one line per item. */
    @GetMapping(value = "/export", produces = "text/plain;charset=UTF-8")
    ResponseEntity<String> export(@PathVariable long menuId) {
        return ResponseEntity.of(shopping.lines(menuId).map(lines -> lines.stream()
                .filter(line -> !line.ticked())
                .map(line -> Stream.of(line.item(), line.quantity() == null ? null : line.quantity().toPlainString(), line.unit())
                        .filter(Objects::nonNull).collect(Collectors.joining(" ")) + "\n")
                .collect(Collectors.joining())));
    }

    @PostMapping("/ticks")
    ResponseEntity<Void> tick(@PathVariable long menuId, @RequestBody LineRef line) {
        return shopping.tick(menuId, line.item(), line.unit())
                ? ResponseEntity.status(HttpStatus.CREATED).build()
                : ResponseEntity.notFound().build();
    }

    @PostMapping("/unticks")
    ResponseEntity<Void> untick(@PathVariable long menuId, @RequestBody LineRef line) {
        shopping.untick(menuId, line.item(), line.unit());
        return ResponseEntity.noContent().build();
    }
}
