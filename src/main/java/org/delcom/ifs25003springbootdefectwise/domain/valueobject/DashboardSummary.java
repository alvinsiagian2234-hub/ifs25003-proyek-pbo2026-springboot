package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

import java.time.LocalDate;
import java.util.List;

public record DashboardSummary(
        LocalDate fromDate,
        LocalDate toDate,
        long activeProductsCount,
        long activeOrdersCount,
        long activeBatchesCount,
        long inspectionsCount,
        QualityMetrics qualityMetrics,
        long totalFindingsCount,
        long totalAffectedUnits,
        long openCorrectiveActionsCount,
        long overdueCorrectiveActionsCount,
        List<DefectCategoryStat> topDefectCategories,
        List<InspectionTrendPoint> inspectionTrend,
        AnomalyInsight anomalyInsight
) {
}
