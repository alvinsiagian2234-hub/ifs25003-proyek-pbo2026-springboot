package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;

public record RecommendedAction(
        String title,
        String description,
        DefectSeverity priority,
        String verificationSuggestion
) {
}
