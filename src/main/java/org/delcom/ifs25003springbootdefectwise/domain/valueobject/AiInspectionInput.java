package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionType;

import java.util.List;

/**
 * Minimal, sanitized data sent to AI service — excludes credentials, tokens, user accounts, and PII.
 */
public record AiInspectionInput(
        String productSku,
        String productName,
        String productType,
        String batchCode,
        InspectionType inspectionType,
        int inspectedQuantity,
        int acceptedQuantity,
        int reworkQuantity,
        int rejectedQuantity,
        String inspectionNotes,
        List<String> allowedCategoryCodes,
        List<String> findingSummaries,
        String deterministicPatternSummary
) {
}
