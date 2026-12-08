package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import java.time.LocalDate;

public record InspectionTrendPoint(
        LocalDate date,
        long inspectionCount,
        QualityMetrics metrics
) {
}
