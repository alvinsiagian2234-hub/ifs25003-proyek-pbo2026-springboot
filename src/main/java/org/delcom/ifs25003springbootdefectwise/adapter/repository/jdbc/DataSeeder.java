package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionBatchStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionOrderStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.port.PasswordHasher;
import org.delcom.ifs25003springbootdefectwise.domain.repository.DefectCategoryRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionBatchRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionOrderRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.UserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class DataSeeder {

    private final UserRepository userRepository;
    private final DefectCategoryRepository defectCategoryRepository;
    private final ProductRepository productRepository;
    private final ProductionOrderRepository orderRepository;
    private final ProductionBatchRepository batchRepository;
    private final PasswordHasher passwordHasher;
    private final String rootUsername;
    private final String rootPassword;
    private final String rootFullName;
    private final boolean seedDemoData;

    public DataSeeder(
            UserRepository userRepository,
            DefectCategoryRepository defectCategoryRepository,
            ProductRepository productRepository,
            ProductionOrderRepository orderRepository,
            ProductionBatchRepository batchRepository,
            PasswordHasher passwordHasher,
            String rootUsername,
            String rootPassword,
            String rootFullName,
            boolean seedDemoData
    ) {
        this.userRepository = userRepository;
        this.defectCategoryRepository = defectCategoryRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.batchRepository = batchRepository;
        this.passwordHasher = passwordHasher;
        this.rootUsername = rootUsername;
        this.rootPassword = rootPassword;
        this.rootFullName = rootFullName;
        this.seedDemoData = seedDemoData;
    }

    public void seed() {
        LocalDateTime now = LocalDateTime.now();
        User admin = seedRootAdmin(now);
        seedDefaultDefectCategories(now);
        if (seedDemoData && admin != null) {
            seedDemoRecords(admin, now);
        }
    }

    private User seedRootAdmin(LocalDateTime now) {
        if (rootUsername == null || rootUsername.isBlank() || rootPassword == null || rootPassword.isBlank()) {
            return userRepository.findByRole(UserRole.ADMIN).stream().findFirst().orElse(null);
        }
        return userRepository.findByUsername(rootUsername.trim()).orElseGet(() -> {
            String fullName = (rootFullName == null || rootFullName.isBlank()) ? "System Administrator" : rootFullName.trim();
            return userRepository.save(new User(
                    null,
                    rootUsername.trim(),
                    passwordHasher.hash(rootPassword),
                    fullName,
                    UserRole.ADMIN,
                    true,
                    null,
                    now,
                    now
            ));
        });
    }

    private void seedDefaultDefectCategories(LocalDateTime now) {
        List<String[]> defaults = List.of(
                new String[]{"SEAM", "Jahitan", "Jahitan terbuka, loncat, atau tidak rata"},
                new String[]{"FABRIC", "Kain/bahan", "Kain berlubang, sobek, atau rusak"},
                new String[]{"STAIN", "Noda", "Noda minyak, tinta, atau kotoran"},
                new String[]{"SIZE", "Ukuran", "Ukuran tidak sesuai spesifikasi pesanan"},
                new String[]{"COLOR", "Warna", "Warna tidak sesuai atau tidak konsisten"},
                new String[]{"ACCESSORY", "Aksesori", "Kancing, resleting, label, atau komponen tidak sesuai"},
                new String[]{"FINISHING", "Finishing", "Benang sisa, tepi tidak rapi, atau hasil setrika kurang baik"},
                new String[]{"OTHER", "Lainnya", "Temuan yang belum memiliki kategori khusus"}
        );
        for (String[] item : defaults) {
            if (defectCategoryRepository.findByCode(item[0]).isEmpty()) {
                defectCategoryRepository.save(new DefectCategory(null, item[0], item[1], item[2], true, now, now));
            }
        }
    }

    private void seedDemoRecords(User admin, LocalDateTime now) {
        Product p = productRepository.findBySku("DW-TSHIRT-01").orElseGet(() ->
                productRepository.save(new Product(null, "DW-TSHIRT-01", "Kaos Combed 30s Navy", "Kaos",
                        "Kaos cotton combed 30s standar produksi konveksi", true, now, now)));
        ProductionOrder order = orderRepository.findByOrderNumber("PO-2026-001").orElseGet(() ->
                orderRepository.save(new ProductionOrder(null, "PO-2026-001", p.id(), "INT-DEMO-01",
                        500, LocalDate.now().plusDays(14), ProductionOrderStatus.IN_PROGRESS,
                        "Pesanan demo produksi awal", admin.id(), now, now)));
        if (batchRepository.findByBatchCode("BATCH-2026-001").isEmpty()) {
            batchRepository.save(new ProductionBatch(null, "BATCH-2026-001", order.id(),
                    500, 250, ProductionBatchStatus.READY_FOR_INSPECTION,
                    now.minusDays(2), null, "Batch siap inspeksi demo", now, now));
        }
    }
}
