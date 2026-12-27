
package com.capstone.api_sentinel.risk.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SecurityRiskCalculatorTest {

    private SecurityRiskCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new SecurityRiskCalculator();
    }

    @Test
    void shouldReturnZeroPointsForLessThanThree401Responses() {
        var result = calculator.calculate(2, 0);

        assertEquals(0, result.unauthorized401Score());
    }

    @Test
    void shouldReturnFivePointsForThree401Responses() {
        var result = calculator.calculate(3, 0);

        assertEquals(5, result.unauthorized401Score());
    }

    @Test
    void shouldReturnTenPointsForFive401Responses() {
        var result = calculator.calculate(5, 0);

        assertEquals(10, result.unauthorized401Score());
    }

    @Test
    void shouldReturnFifteenPointsForTen401Responses() {
        var result = calculator.calculate(10, 0);

        assertEquals(15, result.unauthorized401Score());
    }

    @Test
    void shouldReturnZeroPointsForLessThanThree403Responses() {
        var result = calculator.calculate(0, 2);

        assertEquals(0, result.forbidden403Score());
    }

    @Test
    void shouldReturnFivePointsForThree403Responses() {
        var result = calculator.calculate(0, 3);

        assertEquals(5, result.forbidden403Score());
    }

    @Test
    void shouldReturnTenPointsForFive403Responses() {
        var result = calculator.calculate(0, 5);

        assertEquals(10, result.forbidden403Score());
    }

    @Test
    void shouldReturnFifteenPointsForTen403Responses() {
        var result = calculator.calculate(0, 10);

        assertEquals(15, result.forbidden403Score());
    }

    @Test
    void shouldCalculateCombinedSecurityScore() {
        var result = calculator.calculate(6, 12);

        assertEquals(10, result.unauthorized401Score());
        assertEquals(15, result.forbidden403Score());
        assertEquals(25, result.totalScore());
    }

    @Test
    void shouldNeverExceedThirtyPoints() {
        var result = calculator.calculate(100, 100);

        assertEquals(30, result.totalScore());
    }

    @Test
    void shouldRejectNegative401Count() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(-1, 0)
        );
    }

    @Test
    void shouldRejectNegative403Count() {
        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(0, -1)
        );
    }
}
