package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import java.util.List;

public record AiAnalysisResult(
        String summary,
        List<SuggestedFinding> suggestedFindings,
        List<RecommendedAction> recommendedActions,
        List<String> limitations,
        String rawValidatedJson,
        String provider,
        String model,
        String promptVersion
) {
}
