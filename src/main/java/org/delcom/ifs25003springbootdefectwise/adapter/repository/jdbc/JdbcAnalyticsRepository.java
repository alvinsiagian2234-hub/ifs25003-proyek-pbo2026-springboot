package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.repository.AnalyticsRepository;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.DefectCategoryStat;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionTrendPoint;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcAnalyticsRepository implements AnalyticsRepository {

    private final JdbcHelper jdbc;

    public JdbcAnalyticsRepository(JdbcHelper jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long countActiveProducts() {
        return jdbc.queryOne("SELECT COUNT(*) FROM products WHERE is_active = TRUE",
                ps -> {}, rs -> rs.getLong(1)).orElse(0L);
    }

    @Override
    public long countActiveOrders() {
        return jdbc.queryOne("SELECT COUNT(*) FROM production_orders WHERE status IN ('PLANNED', 'IN_PROGRESS')",
                ps -> {}, rs -> rs.getLong(1)).orElse(0L);
    }

    @Override
    public long countActiveBatches() {
        return jdbc.queryOne("SELECT COUNT(*) FROM production_batches WHERE status IN ('PLANNED', 'IN_PROGRESS', 'READY_FOR_INSPECTION')",
                ps -> {}, rs -> rs.getLong(1)).orElse(0L);
    }

    @Override
    public long countInspections(InspectionFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) FROM inspections i
                JOIN production_batches b ON b.id = i.batch_id
                JOIN production_orders o ON o.id = b.production_order_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        JdbcInspectionRepository.appendFilterClauses(sql, params, filter);
        return jdbc.queryOne(sql.toString(), ps -> JdbcInspectionRepository.bindParams(ps, params),
                rs -> rs.getLong(1)).orElse(0L);
    }

    @Override
    public QualityMetrics aggregateQualityMetrics(InspectionFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT COALESCE(SUM(i.inspected_quantity), 0),
                       COALESCE(SUM(i.accepted_quantity), 0),
                       COALESCE(SUM(i.rework_quantity), 0),
                       COALESCE(SUM(i.rejected_quantity), 0)
                FROM inspections i
                JOIN production_batches b ON b.id = i.batch_id
                JOIN production_orders o ON o.id = b.production_order_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        JdbcInspectionRepository.appendFilterClauses(sql, params, filter);
        return jdbc.queryOne(sql.toString(), ps -> JdbcInspectionRepository.bindParams(ps, params),
                rs -> new QualityMetrics(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)))
                .orElse(new QualityMetrics(0, 0, 0, 0));
    }

    @Override
    public long[] countFindingsAndAffected(InspectionFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(f.id), COALESCE(SUM(f.affected_quantity), 0)
                FROM inspection_findings f
                JOIN inspections i ON i.id = f.inspection_id
                JOIN production_batches b ON b.id = i.batch_id
                JOIN production_orders o ON o.id = b.production_order_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        JdbcInspectionRepository.appendFilterClauses(sql, params, filter);
        return jdbc.queryOne(sql.toString(), ps -> JdbcInspectionRepository.bindParams(ps, params),
                rs -> new long[]{rs.getLong(1), rs.getLong(2)})
                .orElse(new long[]{0L, 0L});
    }

    @Override
    public List<DefectCategoryStat> findTopDefectCategories(InspectionFilter filter, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT c.id, c.code, c.name, COUNT(f.id) AS finding_cnt, COALESCE(SUM(f.affected_quantity), 0) AS affected_sum
                FROM inspection_findings f
                JOIN defect_categories c ON c.id = f.defect_category_id
                JOIN inspections i ON i.id = f.inspection_id
                JOIN production_batches b ON b.id = i.batch_id
                JOIN production_orders o ON o.id = b.production_order_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        JdbcInspectionRepository.appendFilterClauses(sql, params, filter);
        sql.append(" GROUP BY c.id, c.code, c.name ORDER BY finding_cnt DESC, affected_sum DESC, c.code ASC LIMIT ?");
        params.add(Math.max(1, limit));
        return jdbc.queryList(sql.toString(), ps -> JdbcInspectionRepository.bindParams(ps, params),
                rs -> new DefectCategoryStat(
                        rs.getInt("id"),
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getLong("finding_cnt"),
                        rs.getLong("affected_sum")
                ));
    }

    @Override
    public List<InspectionTrendPoint> findInspectionTrend(InspectionFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT CAST(i.inspected_at AS DATE) AS insp_date,
                       COUNT(i.id) AS insp_cnt,
                       COALESCE(SUM(i.inspected_quantity), 0) AS q_insp,
                       COALESCE(SUM(i.accepted_quantity), 0) AS q_acc,
                       COALESCE(SUM(i.rework_quantity), 0) AS q_rew,
                       COALESCE(SUM(i.rejected_quantity), 0) AS q_rej
                FROM inspections i
                JOIN production_batches b ON b.id = i.batch_id
                JOIN production_orders o ON o.id = b.production_order_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        JdbcInspectionRepository.appendFilterClauses(sql, params, filter);
        sql.append(" GROUP BY CAST(i.inspected_at AS DATE) ORDER BY insp_date ASC");
        return jdbc.queryList(sql.toString(), ps -> JdbcInspectionRepository.bindParams(ps, params),
                rs -> new InspectionTrendPoint(
                        JdbcHelper.toLocalDate(rs.getDate("insp_date")),
                        rs.getLong("insp_cnt"),
                        new QualityMetrics(rs.getLong("q_insp"), rs.getLong("q_acc"), rs.getLong("q_rew"), rs.getLong("q_rej"))
                ));
    }

    @Override
    public long[] countOpenAndOverdueActions(LocalDate today, Integer assignedToOrNull) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*),
                       COALESCE(SUM(CASE WHEN due_date IS NOT NULL AND due_date < ? THEN 1 ELSE 0 END), 0)
                FROM corrective_actions
                WHERE status IN ('OPEN', 'IN_PROGRESS', 'WAITING_VERIFICATION')
                """);
        if (assignedToOrNull != null) {
            sql.append(" AND assigned_to = ?");
        }
        return jdbc.queryOne(sql.toString(), ps -> {
            ps.setDate(1, JdbcHelper.toDate(today));
            if (assignedToOrNull != null) {
                ps.setInt(2, assignedToOrNull);
            }
        }, rs -> new long[]{rs.getLong(1), rs.getLong(2)}).orElse(new long[]{0L, 0L});
    }

    @Override
    public List<QualityMetrics> findHistoricalProductMetrics(Integer productId, Integer excludeInspectionId) {
        StringBuilder sql = new StringBuilder("""
                SELECT i.inspected_quantity, i.accepted_quantity, i.rework_quantity, i.rejected_quantity
                FROM inspections i
                JOIN production_batches b ON b.id = i.batch_id
                JOIN production_orders o ON o.id = b.production_order_id
                WHERE o.product_id = ?
                """);
        if (excludeInspectionId != null) {
            sql.append(" AND i.id <> ?");
        }
        sql.append(" ORDER BY i.inspected_at DESC");
        return jdbc.queryList(sql.toString(), ps -> {
            ps.setInt(1, productId);
            if (excludeInspectionId != null) {
                ps.setInt(2, excludeInspectionId);
            }
        }, rs -> new QualityMetrics(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)));
    }
}
