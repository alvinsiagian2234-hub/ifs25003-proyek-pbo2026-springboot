package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import java.math.BigDecimal;
import java.util.Optional;

public record AnomalyInsight(
        boolean sufficientData,
        boolean anomalyDetected,
        long sampleSize,
        Optional<BigDecimal> recentRejectionRate,
        Optional<BigDecimal> baselineRejectionRate,
        String message
) {
}
