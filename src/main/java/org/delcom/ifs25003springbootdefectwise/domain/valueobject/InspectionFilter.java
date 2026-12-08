package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import java.time.LocalDate;

public record InspectionFilter(
        LocalDate fromDate,
        LocalDate toDate,
        Integer productId,
        Integer batchId
) {
}
