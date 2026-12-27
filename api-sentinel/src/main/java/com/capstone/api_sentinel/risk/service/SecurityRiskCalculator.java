
package com.capstone.api_sentinel.risk.service;

import org.springframework.stereotype.Component;

@Component
public class SecurityRiskCalculator {

    public SecurityScore calculate(
            int unauthorized401Count,
            int forbidden403Count
    ) {

        if (unauthorized401Count < 0) {
            throw new IllegalArgumentException(
                    "HTTP 401 count cannot be negative."
            );
        }

        if (forbidden403Count < 0) {
            throw new IllegalArgumentException(
                    "HTTP 403 count cannot be negative."
            );
        }

        int unauthorized401Score =
                calculateSignalScore(unauthorized401Count);

        int forbidden403Score =
                calculateSignalScore(forbidden403Count);

        int totalScore =
                unauthorized401Score + forbidden403Score;

        return new SecurityScore(
                unauthorized401Score,
                forbidden403Score,
                totalScore
        );
    }

    private int calculateSignalScore(int count) {

        if (count >= 10) {
            return 15;
        }

        if (count >= 5) {
            return 10;
        }

        if (count >= 3) {
            return 5;
        }

        return 0;
    }

    public record SecurityScore(
            int unauthorized401Score,
            int forbidden403Score,
            int totalScore
    ) {
    }
}
