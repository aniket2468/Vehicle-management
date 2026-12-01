package com.example.vehicles.billing;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;

/**
 * WORKED EXAMPLE: read this one carefully before starting the exercises.
 *
 * <p>A <b>record</b> is an immutable data carrier. This one line gives you a constructor, the accessors
 * {@code weekStart()} and {@code amount()}, plus {@code equals}, {@code hashCode} and {@code toString}.
 *
 * @param weekStart the Monday of the billing week this payment counts towards ({@link LocalDate}: a date, no time, no zone)
 * @param amount    money paid. Always {@link BigDecimal}, normalised to 2 decimal places
 */
public record Payment(LocalDate weekStart, BigDecimal amount) {

    /**
     * <b>Compact constructor</b>: runs before the fields are assigned. It's the place to validate
     * (and normalise) input, so an invalid Payment can never exist. This idea is called "make illegal states unrepresentable".
     */
    public Payment {
        Objects.requireNonNull(weekStart, "weekStart must not be null");
        Objects.requireNonNull(amount, "amount must not be null");

        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new InvalidPaymentException("weekStart must be a Monday but was " + weekStart.getDayOfWeek());
        }
        if (amount.signum() <= 0) { // signum(): -1 negative, 0 zero, 1 positive. Cheaper than compareTo(ZERO)
            throw new InvalidPaymentException("amount must be positive but was " + amount);
        }
        // "50.000" is a valid 2-dp amount with a trailing zero, so strip zeros before checking the scale.
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidPaymentException("amount must have at most 2 decimal places but was " + amount);
        }
        amount = amount.setScale(2); // normalise: 50 -> 50.00, so equals() and toString() behave predictably
    }
}
