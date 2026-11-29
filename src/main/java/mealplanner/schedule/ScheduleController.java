package mealplanner.schedule;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/schedule")
class ScheduleController {

    private final ScheduleRepository schedules;

    ScheduleController(ScheduleRepository schedules) {
        this.schedules = schedules;
    }

    record PatternRequest(List<Integer> blocks, LocalDate startDate, LocalDate effectiveFrom, ShoppingRule shoppingRule) {
        CustodyPattern toPattern() {
            return new CustodyPattern(blocks, startDate, effectiveFrom == null ? startDate : effectiveFrom, shoppingRule);
        }
    }

    record Day(LocalDate date, DayType dayType) {
    }

    record Days(List<Day> days) {
    }

    @PostMapping("/patterns")
    @ResponseStatus(HttpStatus.CREATED)
    void savePattern(@RequestBody PatternRequest request) {
        schedules.save(request.toPattern());
    }

    @GetMapping("/days")
    Days days(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var schedule = schedules.load().orElseThrow(NoScheduleException::new);
        return new Days(from.datesUntil(to.plusDays(1)).map(d -> new Day(d, schedule.dayType(d))).toList());
    }
}
