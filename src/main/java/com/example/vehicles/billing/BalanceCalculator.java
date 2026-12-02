package com.example.vehicles.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

public class BalanceCalculator {

    private final Clock clock;

    public BalanceCalculator(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }
    /**
     * Calculates what a driver owes for a vehicle: weeks started × weekly rate − payments.
     * Uses an injected {@link Clock} so "today" can be fixed in tests.
     */
    public long weeksElapsed(LocalDate startDate) {
        LocalDate today = LocalDate.now(clock);
        if (startDate.isAfter(today)) {
            return 0;
        }
        return ChronoUnit.WEEKS.between(startDate, today) + 1;
    }

    public BigDecimal totalPaid(List<Payment> payments) {
        return payments.stream().map(Payment::amount)      // Payment → its BigDecimal amount
                .reduce(BigDecimal.ZERO, BigDecimal::add);       // combine them all into one value
    }

    public BigDecimal amountOwed(BigDecimal weeklyRate, LocalDate startDate, List<Payment> payments) {
        // 1. Guard clause: reject bad input first
        if (weeklyRate.signum() <= 0) {
            throw new IllegalArgumentException("weeklyRate must be positive but was " + weeklyRate);
        }

        // 2. What's due: rate × number of weeks
        BigDecimal due = weeklyRate.multiply(BigDecimal.valueOf(weeksElapsed(startDate)));

        // 3. Owed = due − paid, rounded to 2 decimal places
        return due.subtract(totalPaid(payments)).setScale(2, RoundingMode.HALF_EVEN);
    }

    public WeekStatus statusFor(BigDecimal due, BigDecimal paid) {
        if (paid.signum() == 0) {              // nothing paid (signum: -1, 0 or 1, like E3)
            return WeekStatus.MISSED;
        }
        if (paid.compareTo(due) >= 0) {        // paid >= due ?
            return WeekStatus.PAID;
        }
        return WeekStatus.PARTIAL;            // some paid, but not enough
    }

    public Optional<Payment> latestPayment(List<Payment> payments) {
        return payments.stream()
                .max(Comparator.comparing(Payment::weekStart));
    }

    public Map<LocalDate, BigDecimal> paidPerWeek(List<Payment> payments) {
        return payments.stream()
                .collect(Collectors.groupingBy(
                        Payment::weekStart,                                           // 1. group by week
                        TreeMap::new,                                                 // 2. sorted map
                        Collectors.reducing(BigDecimal.ZERO, Payment::amount, BigDecimal::add)));  // 3. sum each week
    }

    public String describe(BigDecimal owed) {
        return switch (owed.signum()) {
            case 1  -> "Owes " + owed.toPlainString();
            case 0  -> "Settled";
            default -> "In credit by " + owed.negate().toPlainString();    // signum is -1 here
        };

    }
}
