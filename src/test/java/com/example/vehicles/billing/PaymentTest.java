package com.example.vehicles.billing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** WORKED EXAMPLE: these tests already pass. Read them as a template for how we test. */
class PaymentTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 23);

    @Test
    void normalisesAmountToTwoDecimalPlaces() {
        // Arrange-Act-Assert: set up, do one thing, check the result.
        var payment = new Payment(MONDAY, new BigDecimal("50"));

        // isEqualTo uses equals() (scale matters), so this proves normalisation happened.
        assertThat(payment.amount()).isEqualTo(new BigDecimal("50.00"));
    }

    @Test
    void acceptsTrailingZerosBeyondTwoDecimalPlaces() {
        assertThat(new Payment(MONDAY, new BigDecimal("50.000")).amount()).isEqualTo(new BigDecimal("50.00"));
    }

    @ParameterizedTest // runs once per value: one test method, many cases
    @ValueSource(strings = {"0", "0.00", "-1", "-0.01"})
    void rejectsZeroOrNegativeAmounts(String amount) {
        assertThatThrownBy(() -> new Payment(MONDAY, new BigDecimal(amount)))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void rejectsFractionsOfAPenny() {
        assertThatThrownBy(() -> new Payment(MONDAY, new BigDecimal("10.005")))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("2 decimal places");
    }

    @Test
    void rejectsWeekStartThatIsNotMonday() {
        var tuesday = MONDAY.plusDays(1);

        assertThatThrownBy(() -> new Payment(tuesday, new BigDecimal("10")))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("TUESDAY");
    }

    @Test
    void recordsWithSameValuesAreEqual() {
        // Records generate equals/hashCode from their components.
        assertThat(new Payment(MONDAY, new BigDecimal("10")))
                .isEqualTo(new Payment(MONDAY, new BigDecimal("10.00")));
    }
}
