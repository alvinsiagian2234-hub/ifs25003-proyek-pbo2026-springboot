package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DefectCategoryStat;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionTrendPoint;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;

import java.time.LocalDate;
import java.util.List;

public interface AnalyticsRepository {
    long countActiveProducts();

    long countActiveOrders();

    long countActiveBatches();

    long countInspections(InspectionFilter filter);

    QualityMetrics aggregateQualityMetrics(InspectionFilter filter);

    long[] countFindingsAndAffected(InspectionFilter filter);

    List<DefectCategoryStat> findTopDefectCategories(InspectionFilter filter, int limit);

    List<InspectionTrendPoint> findInspectionTrend(InspectionFilter filter);

    long[] countOpenAndOverdueActions(LocalDate today, Integer assignedToOrNull);

    List<QualityMetrics> findHistoricalProductMetrics(Integer productId, Integer excludeInspectionId);
}
