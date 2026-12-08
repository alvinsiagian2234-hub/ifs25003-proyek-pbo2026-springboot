package org.delcom.ifs25003springbootdefectwise.domain;

import org.delcom.ifs25003springbootdefectwise.domain.enums.*;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DomainEnumsAndMetricsTest {

    @Test
    void productionOrderTransitions() {
        assertThat(ProductionOrderStatus.DRAFT.canTransitionTo(ProductionOrderStatus.PLANNED)).isTrue();
        assertThat(ProductionOrderStatus.DRAFT.canTransitionTo(ProductionOrderStatus.CANCELLED)).isTrue();
        assertThat(ProductionOrderStatus.DRAFT.canTransitionTo(ProductionOrderStatus.COMPLETED)).isFalse();
        assertThat(ProductionOrderStatus.DRAFT.canTransitionTo(ProductionOrderStatus.DRAFT)).isFalse();
        assertThat(ProductionOrderStatus.DRAFT.canTransitionTo(null)).isFalse();

        assertThat(ProductionOrderStatus.PLANNED.canTransitionTo(ProductionOrderStatus.IN_PROGRESS)).isTrue();
        assertThat(ProductionOrderStatus.PLANNED.canTransitionTo(ProductionOrderStatus.CANCELLED)).isTrue();
        assertThat(ProductionOrderStatus.PLANNED.canTransitionTo(ProductionOrderStatus.DRAFT)).isFalse();

        assertThat(ProductionOrderStatus.IN_PROGRESS.canTransitionTo(ProductionOrderStatus.COMPLETED)).isTrue();
        assertThat(ProductionOrderStatus.IN_PROGRESS.canTransitionTo(ProductionOrderStatus.CANCELLED)).isTrue();
        assertThat(ProductionOrderStatus.IN_PROGRESS.canTransitionTo(ProductionOrderStatus.PLANNED)).isFalse();

        assertThat(ProductionOrderStatus.COMPLETED.canTransitionTo(ProductionOrderStatus.IN_PROGRESS)).isFalse();
        assertThat(ProductionOrderStatus.CANCELLED.canTransitionTo(ProductionOrderStatus.DRAFT)).isFalse();
    }

    @Test
    void productionBatchTransitionsAndInspectable() {
        assertThat(ProductionBatchStatus.PLANNED.canTransitionTo(ProductionBatchStatus.IN_PROGRESS, false)).isTrue();
        assertThat(ProductionBatchStatus.PLANNED.canTransitionTo(ProductionBatchStatus.CANCELLED, false)).isTrue();
        assertThat(ProductionBatchStatus.PLANNED.canTransitionTo(ProductionBatchStatus.COMPLETED, false)).isFalse();
        assertThat(ProductionBatchStatus.PLANNED.canTransitionTo(ProductionBatchStatus.PLANNED, false)).isFalse();
        assertThat(ProductionBatchStatus.PLANNED.canTransitionTo(null, false)).isFalse();

        assertThat(ProductionBatchStatus.IN_PROGRESS.canTransitionTo(ProductionBatchStatus.READY_FOR_INSPECTION, false)).isTrue();
        assertThat(ProductionBatchStatus.IN_PROGRESS.canTransitionTo(ProductionBatchStatus.CANCELLED, false)).isTrue();
        assertThat(ProductionBatchStatus.IN_PROGRESS.canTransitionTo(ProductionBatchStatus.COMPLETED, false)).isFalse();

        assertThat(ProductionBatchStatus.READY_FOR_INSPECTION.canTransitionTo(ProductionBatchStatus.IN_PROGRESS, false)).isTrue();
        assertThat(ProductionBatchStatus.READY_FOR_INSPECTION.canTransitionTo(ProductionBatchStatus.COMPLETED, false)).isTrue();
        assertThat(ProductionBatchStatus.READY_FOR_INSPECTION.canTransitionTo(ProductionBatchStatus.CANCELLED, false)).isTrue();
        assertThat(ProductionBatchStatus.READY_FOR_INSPECTION.canTransitionTo(ProductionBatchStatus.PLANNED, false)).isFalse();

        assertThat(ProductionBatchStatus.COMPLETED.canTransitionTo(ProductionBatchStatus.READY_FOR_INSPECTION, true)).isTrue();
        assertThat(ProductionBatchStatus.COMPLETED.canTransitionTo(ProductionBatchStatus.READY_FOR_INSPECTION, false)).isFalse();
        assertThat(ProductionBatchStatus.COMPLETED.canTransitionTo(ProductionBatchStatus.IN_PROGRESS, true)).isFalse();
        assertThat(ProductionBatchStatus.CANCELLED.canTransitionTo(ProductionBatchStatus.PLANNED, true)).isFalse();

        assertThat(ProductionBatchStatus.IN_PROGRESS.isInspectable()).isTrue();
        assertThat(ProductionBatchStatus.READY_FOR_INSPECTION.isInspectable()).isTrue();
        assertThat(ProductionBatchStatus.PLANNED.isInspectable()).isFalse();
        assertThat(ProductionBatchStatus.COMPLETED.isInspectable()).isFalse();
        assertThat(ProductionBatchStatus.CANCELLED.isInspectable()).isFalse();
    }

    @Test
    void inspectionAndCorrectiveActionTransitions() {
        assertThat(InspectionStatus.DRAFT.isEditable()).isTrue();
        assertThat(InspectionStatus.SUBMITTED.isEditable()).isFalse();
        assertThat(InspectionStatus.REVIEWED.isEditable()).isFalse();

        assertThat(CorrectiveActionStatus.OPEN.canTransitionTo(CorrectiveActionStatus.IN_PROGRESS)).isTrue();
        assertThat(CorrectiveActionStatus.OPEN.canTransitionTo(CorrectiveActionStatus.REJECTED)).isTrue();
        assertThat(CorrectiveActionStatus.OPEN.canTransitionTo(CorrectiveActionStatus.VERIFIED)).isFalse();
        assertThat(CorrectiveActionStatus.OPEN.canTransitionTo(CorrectiveActionStatus.OPEN)).isFalse();
        assertThat(CorrectiveActionStatus.OPEN.canTransitionTo(null)).isFalse();

        assertThat(CorrectiveActionStatus.IN_PROGRESS.canTransitionTo(CorrectiveActionStatus.WAITING_VERIFICATION)).isTrue();
        assertThat(CorrectiveActionStatus.IN_PROGRESS.canTransitionTo(CorrectiveActionStatus.REJECTED)).isTrue();
        assertThat(CorrectiveActionStatus.IN_PROGRESS.canTransitionTo(CorrectiveActionStatus.CLOSED)).isFalse();

        assertThat(CorrectiveActionStatus.WAITING_VERIFICATION.canTransitionTo(CorrectiveActionStatus.VERIFIED)).isTrue();
        assertThat(CorrectiveActionStatus.WAITING_VERIFICATION.canTransitionTo(CorrectiveActionStatus.IN_PROGRESS)).isTrue();
        assertThat(CorrectiveActionStatus.WAITING_VERIFICATION.canTransitionTo(CorrectiveActionStatus.REJECTED)).isTrue();
        assertThat(CorrectiveActionStatus.WAITING_VERIFICATION.canTransitionTo(CorrectiveActionStatus.CLOSED)).isFalse();

        assertThat(CorrectiveActionStatus.VERIFIED.canTransitionTo(CorrectiveActionStatus.CLOSED)).isTrue();
        assertThat(CorrectiveActionStatus.VERIFIED.canTransitionTo(CorrectiveActionStatus.OPEN)).isFalse();

        assertThat(CorrectiveActionStatus.CLOSED.canTransitionTo(CorrectiveActionStatus.OPEN)).isTrue();
        assertThat(CorrectiveActionStatus.CLOSED.canTransitionTo(CorrectiveActionStatus.VERIFIED)).isFalse();

        assertThat(CorrectiveActionStatus.REJECTED.canTransitionTo(CorrectiveActionStatus.OPEN)).isTrue();
        assertThat(CorrectiveActionStatus.REJECTED.canTransitionTo(CorrectiveActionStatus.CLOSED)).isFalse();
    }

    @Test
    void qualityMetricsAndValueObjects() {
        QualityMetrics m = new QualityMetrics(100, 82, 12, 6);
        assertThat(m.acceptanceRate()).contains(new BigDecimal("82.00"));
        assertThat(m.reworkRate()).contains(new BigDecimal("12.00"));
        assertThat(m.rejectionRate()).contains(new BigDecimal("6.00"));
        assertThat(QualityMetrics.formatRate(m.acceptanceRate())).isEqualTo("82.00%");

        QualityMetrics zero = new QualityMetrics(0, 0, 0, 0);
        assertThat(zero.acceptanceRate()).isEmpty();
        assertThat(QualityMetrics.formatRate(zero.acceptanceRate())).isEqualTo("—");
        assertThat(QualityMetrics.percentage(5, -1)).isEmpty();

        DefectCategoryStat stat = new DefectCategoryStat(1, "SEAM", "Jahitan", 3, 15);
        InspectionTrendPoint point = new InspectionTrendPoint(LocalDate.of(2026, 6, 1), 2, m);
        AnomalyInsight anomaly = new AnomalyInsight(false, false, 1, Optional.empty(), Optional.empty(), "Kurang data");
        DashboardSummary summary = new DashboardSummary(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 30),
                1, 2, 3, 4, m, 5, 6, 7, 1, List.of(stat), List.of(point), anomaly);
        assertThat(summary.topDefectCategories()).hasSize(1);

        SuggestedFinding sf = new SuggestedFinding("SEAM", DefectSeverity.MEDIUM, 0.85, "r", List.of("c"));
        RecommendedAction ra = new RecommendedAction("t", "d", DefectSeverity.HIGH, "v");
        AiAnalysisResult ar = new AiAnalysisResult("s", List.of(sf), List.of(ra), List.of("l"), "{}", "p", "m", "v1");
        AiInspectionInput aiIn = new AiInspectionInput("SKU", "Kaos", "Kaos", "B1", InspectionType.FINAL,
                100, 82, 12, 6, "n", List.of("SEAM"), List.of("f"), "p");
        StoredFile file = new StoredFile("a.png", "image/png", 123);
        InspectionFilter filter = new InspectionFilter(null, null, null, null);
        assertThat(ar.suggestedFindings()).containsExactly(sf);
        assertThat(aiIn.batchCode()).isEqualTo("B1");
        assertThat(file.sizeBytes()).isEqualTo(123);
        assertThat(filter.batchId()).isNull();
    }
}
