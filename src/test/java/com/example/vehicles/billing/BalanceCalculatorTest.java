package com.example.vehicles.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Your target: make every test green, one nested class at a time.
 * In IntelliJ, put the cursor inside a nested class and press Ctrl+Shift+R to run only that exercise.
 */
class BalanceCalculatorTest {

    // "Today" is frozen at Friday 2026-11-27, 10:00 UTC. The tests give the same result every day.
    private static final Clock FRIDAY_27_NOV = Clock.fixed(Instant.parse("2026-11-27T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);
    private static final LocalDate MON_16_NOV = LocalDate.of(2026, 11, 16);
    private static final LocalDate MON_23_NOV = LocalDate.of(2026, 11, 23);

    private final BalanceCalculator calculator = new BalanceCalculator(FRIDAY_27_NOV);

    private static Payment pay(LocalDate weekStart, String amount) {
        return new Payment(weekStart, new BigDecimal(amount));
    }

    @Nested
    @DisplayName("E1 weeksElapsed")
    class E1_WeeksElapsed {

        @Test
        void futureStartMeansNoWeeksYet() {
            assertThat(calculator.weeksElapsed(TODAY.plusDays(1))).isZero();
        }

        @Test
        void startingTodayMeansFirstWeekHasStarted() {
            assertThat(calculator.weeksElapsed(TODAY)).isEqualTo(1);
        }

        @Test
        void sixDaysAgoIsStillTheFirstWeek() {
            assertThat(calculator.weeksElapsed(TODAY.minusDays(6))).isEqualTo(1);
        }

        @Test
        void sevenDaysAgoStartsTheSecondWeek() {
            assertThat(calculator.weeksElapsed(TODAY.minusDays(7))).isEqualTo(2);
        }

        @Test
        void countsAcrossMonths() {
            assertThat(calculator.weeksElapsed(LocalDate.of(2026, 1, 5))).isEqualTo(47);
        }

        @Test
        @DisplayName("'today' depends on the time zone: 23:30 UTC is already tomorrow in India")
        void todayDependsOnTheClockZone() {
            var instant = Instant.parse("2026-11-27T23:30:00Z");
            var utc = new BalanceCalculator(Clock.fixed(instant, ZoneOffset.UTC));
            var india = new BalanceCalculator(Clock.fixed(instant, ZoneId.of("Asia/Kolkata")));
            var saturday = LocalDate.of(2026, 11, 28);

            assertThat(utc.weeksElapsed(saturday)).isZero();
            assertThat(india.weeksElapsed(saturday)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("E2 totalPaid")
    class E2_TotalPaid {

        @Test
        void noPaymentsIsZero() {
            // isEqualByComparingTo uses compareTo, so "0" matches 0, 0.00, etc.
            assertThat(calculator.totalPaid(List.of())).isEqualByComparingTo("0");
        }

        @Test
        void sumsAllPayments() {
            var payments = List.of(pay(MON_16_NOV, "50"), pay(MON_23_NOV, "25.50"), pay(MON_23_NOV, "0.10"));

            assertThat(calculator.totalPaid(payments)).isEqualByComparingTo("75.60");
        }

        @Test
        void tenPaymentsOfTenPenceAreExactlyOnePound() {
            var payments = java.util.Collections.nCopies(10, pay(MON_23_NOV, "0.10"));

            assertThat(calculator.totalPaid(payments)).isEqualByComparingTo("1.00"); // with double: 0.9999999999999999
        }
    }

    @Nested
    @DisplayName("E3 amountOwed")
    class E3_AmountOwed {

        @Test
        void owesRateTimesWeeksMinusPaid() {
            // started Mon 16 Nov -> 2 weeks started -> 200 due, 150 paid
            var owed = calculator.amountOwed(new BigDecimal("100"), MON_16_NOV, List.of(pay(MON_16_NOV, "150")));

            assertThat(owed).isEqualTo(new BigDecimal("50.00")); // isEqualTo: value AND scale must match
        }

        @Test
        void alwaysHasTwoDecimalPlacesEvenWithNoPayments() {
            assertThat(calculator.amountOwed(new BigDecimal("100"), MON_16_NOV, List.of()))
                    .isEqualTo(new BigDecimal("200.00"));
        }

        @Test
        void overpaymentIsNegative() {
            var owed = calculator.amountOwed(new BigDecimal("100"), MON_23_NOV, List.of(pay(MON_23_NOV, "130")));

            assertThat(owed).isEqualTo(new BigDecimal("-30.00"));
        }

        @Test
        void nothingOwedBeforeTheStartDate() {
            assertThat(calculator.amountOwed(new BigDecimal("100"), TODAY.plusDays(3), List.of()))
                    .isEqualTo(new BigDecimal("0.00"));
        }

        @Test
        void rejectsNonPositiveRate() {
            assertThatThrownBy(() -> calculator.amountOwed(BigDecimal.ZERO, MON_16_NOV, List.of()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("E4 statusFor")
    class E4_StatusFor {

        @Test
        void nothingPaidIsMissed() {
            assertThat(calculator.statusFor(new BigDecimal("100"), BigDecimal.ZERO)).isEqualTo(WeekStatus.MISSED);
        }

        @Test
        void somePaidIsPartial() {
            assertThat(calculator.statusFor(new BigDecimal("100"), new BigDecimal("40"))).isEqualTo(WeekStatus.PARTIAL);
        }

        @Test
        void exactAmountWithDifferentScaleIsPaid() {
            assertThat(calculator.statusFor(new BigDecimal("100.0"), new BigDecimal("100.00"))).isEqualTo(WeekStatus.PAID);
        }

        @Test
        void overpaidIsPaid() {
            assertThat(calculator.statusFor(new BigDecimal("100"), new BigDecimal("120"))).isEqualTo(WeekStatus.PAID);
        }
    }

    @Nested
    @DisplayName("E5 latestPayment")
    class E5_LatestPayment {

        @Test
        void emptyWhenNoPayments() {
            assertThat(calculator.latestPayment(List.of())).isEmpty();
        }

        @Test
        void findsMostRecentWeekRegardlessOfListOrder() {
            var latest = pay(MON_23_NOV, "10");
            var payments = List.of(pay(MON_16_NOV, "99"), latest, pay(MON_16_NOV, "5"));

            assertThat(calculator.latestPayment(payments)).contains(latest);
        }
    }

    @Nested
    @DisplayName("E6 paidPerWeek")
    class E6_PaidPerWeek {

        @Test
        void sumsPaymentsInTheSameWeekAndSortsByDate() {
            var payments = List.of(pay(MON_23_NOV, "30"), pay(MON_16_NOV, "100"), pay(MON_23_NOV, "20"));

            assertThat(calculator.paidPerWeek(payments)).containsExactly( // containsExactly also checks ORDER
                    entry(MON_16_NOV, new BigDecimal("100.00")),
                    entry(MON_23_NOV, new BigDecimal("50.00")));
        }

        @Test
        void emptyForNoPayments() {
            assertThat(calculator.paidPerWeek(List.of())).isEmpty();
        }
    }

    @Nested
    @DisplayName("E7 describe")
    class E7_Describe {

        @Test
        void positiveOwes() {
            assertThat(calculator.describe(new BigDecimal("50.00"))).isEqualTo("Owes 50.00");
        }

        @Test
        void zeroIsSettled() {
            assertThat(calculator.describe(new BigDecimal("0.00"))).isEqualTo("Settled");
        }

        @Test
        void negativeIsCreditWithoutMinusSign() {
            assertThat(calculator.describe(new BigDecimal("-20.00"))).isEqualTo("In credit by 20.00");
        }

        @Test
        void largeAmountsNeverUseScientificNotation() {
            assertThat(calculator.describe(new BigDecimal("1E+3"))).isEqualTo("Owes 1000");
        }
    }
}
