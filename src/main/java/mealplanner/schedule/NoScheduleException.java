package mealplanner.schedule;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Nothing can be planned until the household has a custody pattern. */
@ResponseStatus(value = HttpStatus.CONFLICT, reason = "No custody pattern has been saved yet")
public class NoScheduleException extends RuntimeException {
}
