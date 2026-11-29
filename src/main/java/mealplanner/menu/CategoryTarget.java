package mealplanner.menu;

/**
 * Category target (kategorimål): the wished-for number of batches of one category in a weekly menu. A target
 * is aimed for but never a requirement.
 *
 * @param min at least this many batches; null means no minimum
 * @param max at most this many batches; null means no maximum
 */
@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record CategoryTarget(Integer min, Integer max) {

    public CategoryTarget {
        if ((min != null && min < 0) || (max != null && max < 0) || (min != null && max != null && min > max)) {
            throw new IllegalArgumentException("a category target needs 0 <= min <= max");
        }
    }

    boolean wantsMore(int count) {
        return min != null && count < min;
    }

    boolean isFull(int count) {
        return max != null && count >= max;
    }
}
