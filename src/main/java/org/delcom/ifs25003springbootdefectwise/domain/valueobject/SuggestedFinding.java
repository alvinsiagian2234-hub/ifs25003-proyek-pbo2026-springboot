package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;

import java.util.List;

public record SuggestedFinding(
        String categoryCode,
        DefectSeverity severity,
        double confidence,
        String reason,
        List<String> possibleCauses
) {
}
