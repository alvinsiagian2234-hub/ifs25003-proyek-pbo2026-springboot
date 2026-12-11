package org.delcom.ifs25003springbootdefectwise.usecase.analytics;

import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.repository.AnalyticsRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionRepository;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AnomalyInsight;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DashboardSummary;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DefectCategoryStat;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionTrendPoint;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

public class DashboardAnalyticsUseCase {

    static final int MIN_BASELINE_SAMPLES = 3;
    private static final BigDecimal ANOMALY_DELTA_THRESHOLD = new BigDecimal("5.00");

    private final AnalyticsRepository analyticsRepository;
    private final InspectionRepository inspectionRepository;
    private final ZoneId appZoneId;

    public DashboardAnalyticsUseCase(
            AnalyticsRepository analyticsRepository,
            InspectionRepository inspectionRepository,
            ZoneId appZoneId
    ) {
        this.analyticsRepository = analyticsRepository;
        this.inspectionRepository = inspectionRepository;
        this.appZoneId = appZoneId;
    }

    public DashboardSummary getSummary(User actor, LocalDate fromDate, LocalDate toDate, Integer productId, Integer batchId) {
        AccessGuard.requireAuthenticated(actor);
        InspectionFilter filter = new InspectionFilter(fromDate, toDate, productId, batchId);
        QualityMetrics metrics = analyticsRepository.aggregateQualityMetrics(filter);
        long[] findingsAndAffected = analyticsRepository.countFindingsAndAffected(filter);
        Integer assigneeScope = actor.role() == UserRole.PRODUCTION_OPERATOR ? actor.id() : null;
        long[] actionsCount = analyticsRepository.countOpenAndOverdueActions(LocalDate.now(appZoneId), assigneeScope);
        List<DefectCategoryStat> topCategories = analyticsRepository.findTopDefectCategories(filter, 6);
        List<InspectionTrendPoint> trend = analyticsRepository.findInspectionTrend(filter);
        AnomalyInsight anomaly = evaluateAnomaly(productId, metrics, null);

        return new DashboardSummary(
                fromDate,
                toDate,
                analyticsRepository.countActiveProducts(),
                analyticsRepository.countActiveOrders(),
                analyticsRepository.countActiveBatches(),
                analyticsRepository.countInspections(filter),
                metrics,
                findingsAndAffected[0],
                findingsAndAffected[1],
                actionsCount[0],
                actionsCount[1],
                topCategories,
                trend,
                anomaly
        );
    }

    public AnomalyInsight evaluateAnomaly(Integer productId, QualityMetrics currentMetrics, Integer excludeInspectionId) {
        Optional<BigDecimal> currentRejectionRate = currentMetrics.rejectionRate();
        if (productId == null || currentRejectionRate.isEmpty()) {
            return new AnomalyInsight(false, false, 0, currentRejectionRate, Optional.empty(),
                    "Pilih produk dengan data inspeksi untuk melihat perbandingan pola terhadap baseline historis.");
        }
        List<QualityMetrics> history = analyticsRepository.findHistoricalProductMetrics(productId, excludeInspectionId);
        if (history.size() < MIN_BASELINE_SAMPLES) {
            return new AnomalyInsight(false, false, history.size(), currentMetrics.rejectionRate(), Optional.empty(),
                    "Analisis pola belum dapat disimpulkan: data historis belum mencukupi (" + history.size()
                            + " dari minimal " + MIN_BASELINE_SAMPLES + " inspeksi pembanding).");
        }
        long totalInspected = history.stream().mapToLong(QualityMetrics::totalInspected).sum();
        long totalRejected = history.stream().mapToLong(QualityMetrics::totalRejected).sum();
        Optional<BigDecimal> baselineOpt = QualityMetrics.percentage(totalRejected, totalInspected);
        BigDecimal currentRate = currentRejectionRate.orElseThrow();
        BigDecimal baselineRate = baselineOpt.orElse(BigDecimal.ZERO);
        BigDecimal delta = currentRate.subtract(baselineRate);
        boolean anomalyDetected = delta.compareTo(ANOMALY_DELTA_THRESHOLD) >= 0;

        String msg = anomalyDetected
                ? "Indikasi lonjakan rejection rate (" + currentRate + "% vs baseline " + baselineRate + "% dari " + history.size() + " inspeksi historis)."
                : "Rejection rate terkini (" + currentRate + "%) berada dalam rentang normal terhadap baseline historis (" + baselineRate + "%).";
        return new AnomalyInsight(true, anomalyDetected, history.size(), Optional.of(currentRate), Optional.of(baselineRate), msg);
    }

    public String exportInspectionsCsv(User actor, InspectionFilter filter) {
        AccessGuard.requireAuthenticated(actor);
        List<Inspection> rows = inspectionRepository.findFiltered(filter);
        StringBuilder sb = new StringBuilder();
        sb.append("ID,BatchID,Type,Status,Inspected,Accepted,Rework,Rejected,AcceptanceRate,ReworkRate,RejectionRate,InspectedAt\n");
        for (Inspection i : rows) {
            QualityMetrics qm = new QualityMetrics(i.inspectedQuantity(), i.acceptedQuantity(), i.reworkQuantity(), i.rejectedQuantity());
            sb.append(i.id()).append(',')
                    .append(i.batchId()).append(',')
                    .append(i.inspectionType()).append(',')
                    .append(i.inspectionStatus()).append(',')
                    .append(i.inspectedQuantity()).append(',')
                    .append(i.acceptedQuantity()).append(',')
                    .append(i.reworkQuantity()).append(',')
                    .append(i.rejectedQuantity()).append(',')
                    .append(QualityMetrics.formatRate(qm.acceptanceRate())).append(',')
                    .append(QualityMetrics.formatRate(qm.reworkRate())).append(',')
                    .append(QualityMetrics.formatRate(qm.rejectionRate())).append(',')
                    .append(i.inspectedAt()).append('\n');
        }
        return sb.toString();
    }
}
