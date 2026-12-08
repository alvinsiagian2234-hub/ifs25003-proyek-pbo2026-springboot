package org.delcom.ifs25003springbootdefectwise.usecase.production;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionBatchStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionOrderStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionBatchRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionOrderRepository;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDateTime;
import java.util.List;

public class ProductionBatchUseCase {

    private final ProductionBatchRepository batchRepository;
    private final ProductionOrderRepository orderRepository;
    private final InspectionRepository inspectionRepository;
    private final ActivityLogRepository activityLogRepository;

    public ProductionBatchUseCase(
            ProductionBatchRepository batchRepository,
            ProductionOrderRepository orderRepository,
            InspectionRepository inspectionRepository,
            ActivityLogRepository activityLogRepository
    ) {
        this.batchRepository = batchRepository;
        this.orderRepository = orderRepository;
        this.inspectionRepository = inspectionRepository;
        this.activityLogRepository = activityLogRepository;
    }

    public List<ProductionBatch> listAll(User actor) {
        AccessGuard.requireAuthenticated(actor);
        return batchRepository.findAll();
    }

    public List<ProductionBatch> listByOrder(User actor, Integer orderId) {
        AccessGuard.requireAuthenticated(actor);
        return batchRepository.findByProductionOrderId(orderId);
    }

    public ProductionBatch getById(User actor, Integer id) {
        AccessGuard.requireAuthenticated(actor);
        return batchRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Batch produksi tidak ditemukan."));
    }

    public ProductionBatch create(User actor, String batchCode, Integer orderId, int targetQuantity, String notes) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        ProductionOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Pesanan produksi tidak ditemukan."));
        if (order.status() == ProductionOrderStatus.CANCELLED || order.status() == ProductionOrderStatus.COMPLETED) {
            throw new ValidationException("Tidak dapat membuat batch pada pesanan yang sudah selesai atau dibatalkan.");
        }
        LocalDateTime now = LocalDateTime.now();
        ProductionBatch candidate = new ProductionBatch(
                null, batchCode, orderId, targetQuantity, 0, ProductionBatchStatus.PLANNED,
                null, null, notes, now, now);
        if (batchRepository.findByBatchCode(candidate.batchCode()).isPresent()) {
            throw new ValidationException("Kode batch produksi sudah digunakan.");
        }
        ProductionBatch saved = batchRepository.save(candidate);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCTION_BATCH", saved.id(),
                "CREATE_BATCH", "Membuat batch " + saved.batchCode(), now));
        return saved;
    }

    public ProductionBatch updateProgress(
            User actor,
            Integer batchId,
            int producedQuantity,
            ProductionBatchStatus targetStatus,
            String notes
    ) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.PRODUCTION_OPERATOR);
        ProductionBatch existing = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch produksi tidak ditemukan."));
        boolean isAdmin = actor.role() == UserRole.ADMIN;
        ProductionBatchStatus nextStatus = targetStatus != null ? targetStatus : existing.status();
        if (nextStatus != existing.status() && !existing.status().canTransitionTo(nextStatus, isAdmin)) {
            throw new ValidationException("Perubahan status batch dari " + existing.status() + " ke " + nextStatus + " tidak diizinkan.");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startedAt = existing.startedAt();
        if (startedAt == null && (nextStatus == ProductionBatchStatus.IN_PROGRESS || producedQuantity > 0)) {
            startedAt = now;
        }
        LocalDateTime completedAt = nextStatus == ProductionBatchStatus.COMPLETED ? now : existing.completedAt();
        ProductionBatch saved = batchRepository.save(new ProductionBatch(
                existing.id(), existing.batchCode(), existing.productionOrderId(), existing.targetQuantity(),
                producedQuantity, nextStatus, startedAt, completedAt, notes, existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCTION_BATCH", saved.id(),
                "UPDATE_BATCH", "Progres batch " + saved.batchCode() + ": aktual=" + producedQuantity + ", status=" + nextStatus, now));
        return saved;
    }

    public void delete(User actor, Integer id) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        ProductionBatch existing = batchRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Batch produksi tidak ditemukan."));
        if (inspectionRepository.countByBatchId(id) > 0) {
            throw new ValidationException("Batch yang sudah memiliki riwayat inspeksi tidak dapat dihapus permanen.");
        }
        batchRepository.deleteById(id);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCTION_BATCH", id,
                "DELETE_BATCH", "Menghapus batch " + existing.batchCode(), LocalDateTime.now()));
    }
}
