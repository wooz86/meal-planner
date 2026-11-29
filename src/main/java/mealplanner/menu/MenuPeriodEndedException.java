package mealplanner.menu;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** A weekly menu whose period has ended is kept as it was; the next menu's cooldown is based on it. */
@ResponseStatus(value = HttpStatus.CONFLICT, reason = "The period of this weekly menu has ended")
public class MenuPeriodEndedException extends RuntimeException {
}
