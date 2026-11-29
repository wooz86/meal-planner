package mealplanner.menu;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** An accepted weekly menu is decided; it is changed day by day, not regenerated. */
@ResponseStatus(value = HttpStatus.CONFLICT, reason = "The weekly menu for this period is already accepted")
public class MenuAlreadyAcceptedException extends RuntimeException {
}
