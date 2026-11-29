package mealplanner.menu;

import mealplanner.schedule.DayType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/menus")
class MenuController {

    private final MenuService service;
    private final MenuRepository menus;
    private final Clock clock;

    MenuController(MenuService service, MenuRepository menus, Clock clock) {
        this.service = service;
        this.menus = menus;
        this.clock = clock;
    }

    record ProposeRequest(LocalDate date) {
    }

    record BatchView(long recipeId, String recipeName, boolean cookingDay) {
    }

    record DayView(LocalDate date, DayType dayType, DayDecision decision, int eaters, BatchView batch, Set<MenuDay.Marker> markers) {
    }

    record MenuView(long id, LocalDate start, LocalDate end, MenuStatus status, List<DayView> days) {
        static MenuView of(StoredMenu stored) {
            WeeklyMenu menu = stored.menu();
            return new MenuView(stored.id(), menu.start(), menu.end(), stored.status(), menu.days().stream()
                    .map(d -> new DayView(d.date(), d.dayType(), d.decision(), d.eaters(),
                            menu.batchOn(d.date())
                                    .map(b -> new BatchView(b.recipe().id(), b.recipe().name(), b.cookingDay().equals(d.date())))
                                    .orElse(null),
                            d.markers()))
                    .toList());
        }
    }

    @PostMapping
    ResponseEntity<MenuView> propose(@RequestBody(required = false) ProposeRequest request) {
        LocalDate date = request == null || request.date() == null ? LocalDate.now(clock) : request.date();
        var stored = service.propose(date);
        return ResponseEntity.created(URI.create("/api/menus/" + stored.id())).body(MenuView.of(stored));
    }

    @GetMapping("/{id}")
    ResponseEntity<MenuView> get(@PathVariable long id) {
        return ResponseEntity.of(menus.find(id).map(MenuView::of));
    }

    @PostMapping("/{id}/accept")
    ResponseEntity<MenuView> accept(@PathVariable long id) {
        return ResponseEntity.of(service.accept(id).map(MenuView::of));
    }

    record AlternativeView(long recipeId, String recipeName, boolean onCooldown) {
    }

    record Alternatives(List<AlternativeView> alternatives) {
    }

    record SwapRequest(Long recipeId) {
    }

    @GetMapping("/{id}/days/{date}/alternatives")
    ResponseEntity<Alternatives> alternatives(@PathVariable long id,
                                              @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.of(service.alternatives(id, date).map(list -> new Alternatives(list.stream()
                .map(a -> new AlternativeView(a.recipe().id(), a.recipe().name(), a.onCooldown())).toList())));
    }

    @PostMapping("/{id}/days/{date}/swap")
    ResponseEntity<MenuView> swap(@PathVariable long id,
                                  @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                  @RequestBody(required = false) SwapRequest request) {
        return ResponseEntity.of(service.swap(id, date, request == null ? null : request.recipeId()).map(MenuView::of));
    }

    record DayChange(DayDecision decision, Integer eaters) {
    }

    @PatchMapping("/{id}/days/{date}")
    ResponseEntity<MenuView> adjustDay(@PathVariable long id,
                                       @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                       @RequestBody DayChange change) {
        return ResponseEntity.of(service.adjustDay(id, date, change.decision(), change.eaters()).map(MenuView::of));
    }

    @GetMapping
    ResponseEntity<MenuView> covering(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.of(menus.findCovering(date).map(MenuView::of));
    }
}
