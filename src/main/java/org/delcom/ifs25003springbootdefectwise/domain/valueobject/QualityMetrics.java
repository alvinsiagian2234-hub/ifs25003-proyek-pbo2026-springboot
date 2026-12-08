package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

public record QualityMetrics(
        long totalInspected,
        long totalAccepted,
        long totalRework,
        long totalRejected
) {
    public Optional<BigDecimal> acceptanceRate() {
        return percentage(totalAccepted, totalInspected);
    }

    public Optional<BigDecimal> reworkRate() {
        return percentage(totalRework, totalInspected);
    }

    public Optional<BigDecimal> rejectionRate() {
        return percentage(totalRejected, totalInspected);
    }

    public static Optional<BigDecimal> percentage(long numerator, long denominator) {
        if (denominator <= 0) {
            return Optional.empty();
        }
        return Optional.of(BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP));
    }

    public static String formatRate(Optional<BigDecimal> rate) {
        return rate.map(v -> v.setScale(2, RoundingMode.HALF_UP) + "%").orElse("—");
    }
}
