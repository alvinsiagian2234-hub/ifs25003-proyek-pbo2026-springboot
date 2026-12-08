package org.delcom.ifs25003springbootdefectwise.usecase.product;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionOrderRepository;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDateTime;
import java.util.List;

public class ProductUseCase {

    private final ProductRepository productRepository;
    private final ProductionOrderRepository orderRepository;
    private final ActivityLogRepository activityLogRepository;

    public ProductUseCase(
            ProductRepository productRepository,
            ProductionOrderRepository orderRepository,
            ActivityLogRepository activityLogRepository
    ) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.activityLogRepository = activityLogRepository;
    }

    public List<Product> search(User actor, String query, Boolean activeOnly, String sortBy, boolean ascending) {
        AccessGuard.requireAuthenticated(actor);
        return productRepository.search(query, activeOnly, sortBy, ascending);
    }

    public List<Product> listActive(User actor) {
        AccessGuard.requireAuthenticated(actor);
        return productRepository.findAllActive();
    }

    public Product getById(User actor, Integer id) {
        AccessGuard.requireAuthenticated(actor);
        return productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produk yang dipilih tidak ditemukan atau sudah tidak aktif."));
    }

    public Product create(User actor, String sku, String name, String productType, String description) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        LocalDateTime now = LocalDateTime.now();
        Product candidate = new Product(null, sku, name, productType, description, true, now, now);
        if (productRepository.findBySku(candidate.sku()).isPresent()) {
            throw new ValidationException("SKU produk sudah terdaftar.");
        }
        Product saved = productRepository.save(candidate);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCT", saved.id(), "CREATE_PRODUCT",
                "Menambah produk " + saved.sku(), now));
        return saved;
    }

    public Product update(User actor, Integer id, String sku, String name, String productType, String description, boolean active) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produk tidak ditemukan."));
        LocalDateTime now = LocalDateTime.now();
        Product candidate = new Product(existing.id(), sku, name, productType, description, active, existing.createdAt(), now);
        productRepository.findBySku(candidate.sku())
                .filter(other -> !other.id().equals(id))
                .ifPresent(other -> {
                    throw new ValidationException("SKU produk sudah digunakan oleh produk lain.");
                });
        Product saved = productRepository.save(candidate);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCT", saved.id(), "UPDATE_PRODUCT",
                "Memperbarui produk " + saved.sku() + " (aktif=" + active + ")", now));
        return saved;
    }

    public void delete(User actor, Integer id) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Produk tidak ditemukan."));
        if (orderRepository.countByProductId(id) > 0) {
            throw new ValidationException("Produk sudah digunakan pada pesanan produksi dan tidak dapat dihapus permanen. Nonaktifkan produk sebagai gantinya.");
        }
        productRepository.deleteById(id);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "PRODUCT", id, "DELETE_PRODUCT",
                "Menghapus produk " + existing.sku(), LocalDateTime.now()));
    }
}
