package org.delcom.ifs25003springbootdefectwise.usecase.production;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionOrderStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionBatchRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionOrderRepository;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ProductionOrderUseCase {

    private final ProductionOrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductionBatchRepository batchRepository;
    private final ActivityLogRepository activityLogRepository;

    public ProductionOrderUseCase(
            ProductionOrderRepository orderRepository,
            ProductRepository productRepository,
            ProductionBatchRepository batchRepository,
            ActivityLogRepository activityLogRepository
    ) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.activityLogRepository = activityLogRepository;
    }

    public List<ProductionOrder> listAll(User actor) {
        AccessGuard.requireAuthenticated(actor);
        return orderRepository.findAll();
    }

    public ProductionOrder getById(User actor, Integer id) {
        AccessGuard.requireAuthenticated(actor);
        return orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pesanan produksi tidak ditemukan."));
    }

    public ProductionOrder create(
            User actor,
            String orderNumber,
            Integer productId,
            String customerReference,
            int plannedQuantity,
            LocalDate dueDate,
            ProductionOrderStatus initialStatus,
            String notes
    ) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Produk yang dipilih tidak ditemukan atau sudah tidak aktif."));
        if (!product.active()) {
            throw new ValidationException("Produk yang dipilih tidak ditemukan atau sudah tidak aktif.");
        }
        ProductionOrderStatus status = initialStatus != null ? initialStatus : ProductionOrderStatus.DRAFT;
        if (status == ProductionOrderStatus.COMPLETED || status == ProductionOrderStatus.CANCELLED) {
            throw new ValidationException("Pesanan baru tidak dapat langsung berstatus selesai atau dibatalkan.");
        }
        LocalDateTime now = LocalDateTime.now();
        ProductionOrder candidate = new ProductionOrder(
                null, orderNumber, productId, customerReference, plannedQuantity, dueDate, status, notes, actor.id(), now, now);
        if (orderRepository.findByOrderNumber(candidate.orderNumber()).isPresent()) {
            throw new ValidationException("Nomor pesanan produksi sudah digunakan.");
        }
        ProductionOrder saved = orderRepository.save(candidate);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCTION_ORDER", saved.id(),
                "CREATE_ORDER", "Membuat pesanan " + saved.orderNumber(), now));
        return saved;
    }

    public ProductionOrder update(
            User actor,
            Integer id,
            String customerReference,
            int plannedQuantity,
            LocalDate dueDate,
            String notes
    ) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        ProductionOrder existing = orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pesanan produksi tidak ditemukan."));
        if (existing.status() == ProductionOrderStatus.COMPLETED || existing.status() == ProductionOrderStatus.CANCELLED) {
            throw new ValidationException("Pesanan yang sudah selesai atau dibatalkan tidak dapat diubah.");
        }
        LocalDateTime now = LocalDateTime.now();
        ProductionOrder saved = orderRepository.save(new ProductionOrder(
                existing.id(), existing.orderNumber(), existing.productId(), customerReference, plannedQuantity,
                dueDate, existing.status(), notes, existing.createdBy(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCTION_ORDER", saved.id(),
                "UPDATE_ORDER", "Memperbarui pesanan " + saved.orderNumber(), now));
        return saved;
    }

    public ProductionOrder changeStatus(User actor, Integer id, ProductionOrderStatus targetStatus) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        ProductionOrder existing = orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pesanan produksi tidak ditemukan."));
        if (!existing.status().canTransitionTo(targetStatus)) {
            throw new ValidationException("Perubahan status pesanan dari " + existing.status() + " ke " + targetStatus + " tidak diizinkan.");
        }
        LocalDateTime now = LocalDateTime.now();
        ProductionOrder saved = orderRepository.save(new ProductionOrder(
                existing.id(), existing.orderNumber(), existing.productId(), existing.customerReference(),
                existing.plannedQuantity(), existing.dueDate(), targetStatus, existing.notes(),
                existing.createdBy(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCTION_ORDER", saved.id(),
                "CHANGE_ORDER_STATUS", "Status pesanan menjadi " + targetStatus, now));
        return saved;
    }

    public void delete(User actor, Integer id) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        ProductionOrder existing = orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pesanan produksi tidak ditemukan."));
        if (batchRepository.countByProductionOrderId(id) > 0) {
            throw new ValidationException("Pesanan yang sudah memiliki batch produksi tidak dapat dihapus permanen.");
        }
        orderRepository.deleteById(id);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCTION_ORDER", id,
                "DELETE_ORDER", "Menghapus pesanan " + existing.orderNumber(), LocalDateTime.now()));
    }
}
