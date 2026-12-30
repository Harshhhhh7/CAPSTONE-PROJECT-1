
package com.capstone.api_sentinel.risk.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReliabilityRiskCalculatorTest {

    private ReliabilityRiskCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new ReliabilityRiskCalculator();
    }

    @Test
    void shouldReturnZeroFailurePointsWhenFailureRateIsBelowFivePercent() {

        var result = calculator.calculate(100, 4, 500, 0);

        assertEquals(0, result.failureRateScore());
    }

    @Test
    void shouldReturnTenFailurePointsAtFivePercent() {

        var result = calculator.calculate(100, 5, 500, 0);

        assertEquals(10, result.failureRateScore());
    }

    @Test
    void shouldReturnTwentyFailurePointsAtTenPercent() {

        var result = calculator.calculate(100, 10, 500, 0);

        assertEquals(20, result.failureRateScore());
    }

    @Test
    void shouldReturnThirtyFailurePointsAtTwentyFivePercent() {

        var result = calculator.calculate(100, 25, 500, 0);

        assertEquals(30, result.failureRateScore());
    }

    @Test
    void shouldReturnFortyFailurePointsAtFiftyPercent() {

        var result = calculator.calculate(100, 50, 500, 0);

        assertEquals(40, result.failureRateScore());
    }

    @Test
    void shouldReturnZeroResponsePointsBelowOneSecond() {

        var result = calculator.calculate(20, 0, 999, 0);

        assertEquals(0, result.responseTimeScore());
    }

    @Test
    void shouldReturnFiveResponsePointsAtOneSecond() {

        var result = calculator.calculate(20, 0, 1000, 0);

        assertEquals(5, result.responseTimeScore());
    }

    @Test
    void shouldReturnTenResponsePointsAboveTwoSeconds() {

        var result = calculator.calculate(20, 0, 2001, 0);

        assertEquals(10, result.responseTimeScore());
    }

    @Test
    void shouldReturnTwentyResponsePointsAboveFiveSeconds() {

        var result = calculator.calculate(20, 0, 5001, 0);

        assertEquals(20, result.responseTimeScore());
    }

    @Test
    void shouldReturnZeroConsecutiveFailurePointsForOneFailure() {

        var result = calculator.calculate(20, 0, 500, 1);

        assertEquals(0, result.consecutiveFailureScore());
    }

    @Test
    void shouldReturnFiveConsecutiveFailurePointsForTwoFailures() {

        var result = calculator.calculate(20, 0, 500, 2);

        assertEquals(5, result.consecutiveFailureScore());
    }

    @Test
    void shouldReturnTenConsecutiveFailurePointsForFourFailures() {

        var result = calculator.calculate(20, 0, 500, 4);

        assertEquals(10, result.consecutiveFailureScore());
    }

    @Test
    void shouldCalculateCorrectTotalReliabilityScore() {

        var result = calculator.calculate(20, 6, 3000, 2);

        assertEquals(30, result.failureRateScore());
        assertEquals(10, result.responseTimeScore());
        assertEquals(5, result.consecutiveFailureScore());
        assertEquals(45, result.totalScore());
    }

    @Test
    void shouldRejectFewerThanFiveMonitoringChecks() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(4, 0, 500, 0)
        );
    }

    @Test
    void shouldRejectFailedChecksGreaterThanTotalChecks() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(10, 11, 500, 0)
        );
    }

    @Test
    void shouldRejectNegativeResponseTime() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(10, 0, -1, 0)
        );
    }

    @Test
    void shouldRejectNegativeConsecutiveFailures() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(10, 0, 500, -1)
        );
    }
}
