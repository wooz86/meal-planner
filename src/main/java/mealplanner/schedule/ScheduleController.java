package mealplanner.schedule;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    record MovedShoppingDay(LocalDate original, LocalDate moved) {
    }

    record Block(LocalDate from, LocalDate to, boolean weekendBlock) {
    }

    record Period(LocalDate start, LocalDate end, List<Day> days, List<Block> childDayBlocks) {
        static Period of(MenuPeriod period) {
            return new Period(period.start(), period.end(),
                    period.days().stream().map(d -> new Day(d.date(), d.dayType())).toList(),
                    period.childDayBlocks().stream().map(b -> new Block(b.from(), b.to(), b.isWeekendBlock())).toList());
        }
    }

    @PostMapping("/moved-shopping-days")
    @ResponseStatus(HttpStatus.CREATED)
    void moveShoppingDay(@RequestBody MovedShoppingDay move) {
        if (move.original() == null || move.moved() == null) {
            throw new IllegalArgumentException("both the original and the moved shopping day are needed");
        }
        schedules.moveShoppingDay(move.original(), move.moved());
    }

    @PostMapping("/overrides")
    @ResponseStatus(HttpStatus.CREATED)
    void override(@RequestBody Day override) {
        if (override.date() == null || override.dayType() == null) {
            throw new IllegalArgumentException("an override needs a date and a day type");
        }
        schedules.override(override.date(), override.dayType());
    }

    @DeleteMapping("/overrides/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeOverride(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        schedules.removeOverride(date);
    }

    record PreschoolFreeDay(LocalDate date) {
    }

    @PostMapping("/preschool-free-days")
    @ResponseStatus(HttpStatus.CREATED)
    void addPreschoolFreeDay(@RequestBody PreschoolFreeDay day) {
        if (day.date() == null) {
            throw new IllegalArgumentException("a preschool-free day needs a date");
        }
        schedules.addPreschoolFreeDay(day.date());
    }

    @DeleteMapping("/preschool-free-days/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removePreschoolFreeDay(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        schedules.removePreschoolFreeDay(date);
    }

    @GetMapping("/period")
    Period period(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Period.of(schedules.load().orElseThrow(NoScheduleException::new).menuPeriod(date));
    }

    @GetMapping("/days")
    Days days(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        var schedule = schedules.load().orElseThrow(NoScheduleException::new);
        return new Days(from.datesUntil(to.plusDays(1)).map(d -> new Day(d, schedule.dayType(d))).toList());
    }
}
