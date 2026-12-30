
package com.capstone.api_sentinel.incident.service;

import com.capstone.api_sentinel.discovery.entity.BusinessPriority;
import com.capstone.api_sentinel.incident.entity.BusinessImpactLevel;
import com.capstone.api_sentinel.incident.entity.IncidentSeverity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BusinessImpactCalculatorTest {

    private BusinessImpactCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new BusinessImpactCalculator();
    }

    @Test
    void shouldCalculateCriticalBusinessImpact() {

        var result = calculator.calculate(
                BusinessPriority.CRITICAL,
                IncidentSeverity.HIGH
        );

        assertEquals(12, result.score());
        assertEquals(BusinessImpactLevel.CRITICAL, result.level());
        assertTrue(result.explanation().contains("CRITICAL"));
        assertTrue(result.explanation().contains("12 out of 16"));
    }

    @Test
    void shouldCalculateLowBusinessImpact() {

        var result = calculator.calculate(
                BusinessPriority.LOW,
                IncidentSeverity.LOW
        );

        assertEquals(1, result.score());
        assertEquals(BusinessImpactLevel.LOW, result.level());
    }

    @Test
    void shouldCalculateMediumBusinessImpact() {

        var result = calculator.calculate(
                BusinessPriority.MEDIUM,
                IncidentSeverity.HIGH
        );

        assertEquals(6, result.score());
        assertEquals(BusinessImpactLevel.MEDIUM, result.level());
    }

    @Test
    void shouldCalculateHighBusinessImpact() {

        var result = calculator.calculate(
                BusinessPriority.HIGH,
                IncidentSeverity.HIGH
        );

        assertEquals(9, result.score());
        assertEquals(BusinessImpactLevel.HIGH, result.level());
    }

    @Test
    void shouldRejectNullBusinessPriority() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        null,
                        IncidentSeverity.HIGH
                )
        );
    }

    @Test
    void shouldRejectNullIncidentSeverity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        BusinessPriority.HIGH,
                        null
                )
        );
    }
}
