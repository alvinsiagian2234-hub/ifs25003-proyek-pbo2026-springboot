package org.delcom.ifs25003springbootdefectwise.usecase;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc.*;
import org.delcom.ifs25003springbootdefectwise.adapter.security.BcryptPasswordHasher;
import org.delcom.ifs25003springbootdefectwise.adapter.storage.LocalFileStorage;
import org.delcom.ifs25003springbootdefectwise.config.AppConfig;
import org.delcom.ifs25003springbootdefectwise.config.DatabaseConfig;
import org.delcom.ifs25003springbootdefectwise.domain.entity.*;
import org.delcom.ifs25003springbootdefectwise.domain.enums.*;
import org.delcom.ifs25003springbootdefectwise.domain.exception.*;
import org.delcom.ifs25003springbootdefectwise.domain.port.FileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.repository.*;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.AuthUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.UserManagementUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.defect.DefectCategoryUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionOrderUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthAndMasterDataUseCasesTest {

    private static final byte[] VALID_PNG = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};

    @TempDir
    Path tempDir;

    private HikariDataSource ds;
    private UserRepository userRepo;
    private ProductRepository productRepo;
    private ProductionOrderRepository orderRepo;
    private ProductionBatchRepository batchRepo;
    private DefectCategoryRepository categoryRepo;
    private InspectionRepository inspectionRepo;
    private ActivityLogRepository logRepo;
    private FileStorage fileStorage;
    private BcryptPasswordHasher hasher;

    private AuthUseCase authUseCase;
    private UserManagementUseCase userMgmtUseCase;
    private ProductUseCase productUseCase;
    private DefectCategoryUseCase categoryUseCase;
    private ProductionOrderUseCase orderUseCase;
    private ProductionBatchUseCase batchUseCase;

    private User admin;
    private User qc;
    private User operator;

    @BeforeEach
    void setUp() {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl("jdbc:h2:mem:uc1_" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");
        cfg.setUsername("sa");
        cfg.setPassword("");
        cfg.setMaximumPoolSize(4);
        ds = new HikariDataSource(cfg);

        AppConfig appConfig = new AppConfig();
        JdbcTransactionManager tx = appConfig.jdbcTransactionManager(ds);
        JdbcHelper jdbc = appConfig.jdbcHelper(tx);
        SchemaInitializer schema = appConfig.schemaInitializer(jdbc);
        hasher = (BcryptPasswordHasher) appConfig.passwordHasher();
        fileStorage = appConfig.fileStorage(tempDir.toString(), 5);
        userRepo = appConfig.userRepository(jdbc, schema);
        productRepo = appConfig.productRepository(jdbc, schema);
        orderRepo = appConfig.productionOrderRepository(jdbc, schema);
        batchRepo = appConfig.productionBatchRepository(jdbc, schema);
        categoryRepo = appConfig.defectCategoryRepository(jdbc, schema);
        inspectionRepo = appConfig.inspectionRepository(jdbc, schema);
        logRepo = appConfig.activityLogRepository(jdbc, schema);

        appConfig.dataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, hasher,
                "admin", "AdminPass123!", "Admin Utama", false);

        authUseCase = appConfig.authUseCase(userRepo, hasher, fileStorage, logRepo, true);
        userMgmtUseCase = appConfig.userManagementUseCase(userRepo, hasher, logRepo);
        productUseCase = appConfig.productUseCase(productRepo, orderRepo, logRepo);
        categoryUseCase = appConfig.defectCategoryUseCase(categoryRepo, logRepo);
        orderUseCase = appConfig.productionOrderUseCase(orderRepo, productRepo, batchRepo, logRepo);
        batchUseCase = appConfig.productionBatchUseCase(batchRepo, orderRepo, inspectionRepo, logRepo);

        admin = userRepo.findByUsername("admin").orElseThrow();
        qc = userMgmtUseCase.createUser(admin, "qc1", "QcPass123!", "Petugas QC", UserRole.QC_INSPECTOR);
        operator = userMgmtUseCase.createUser(admin, "op1", "OpPass123!", "Operator Satu", UserRole.PRODUCTION_OPERATOR);
    }

    @AfterEach
    void tearDown() {
        ds.close();
    }

    @Test
    void authAndUserManagementFlowsAndGuards() {
        assertThat(authUseCase.isSelfRegistrationAllowed()).isTrue();
        assertThat(authUseCase.login("admin", "AdminPass123!").role()).isEqualTo(UserRole.ADMIN);
        authUseCase.logout(admin);
        authUseCase.logout(null);

        assertThatThrownBy(() -> authUseCase.login(null, "x")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.login(" ", "x")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.login("admin", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.login("admin", " ")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.login("missing", "AdminPass123!")).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> authUseCase.login("admin", "WrongPass!")).isInstanceOf(AuthorizationException.class);

        // Self-registration always creates PRODUCTION_OPERATOR
        User reg = authUseCase.register("newop", "StrongPass1!", "Operator Baru");
        assertThat(reg.role()).isEqualTo(UserRole.PRODUCTION_OPERATOR);
        assertThatThrownBy(() -> authUseCase.register("newop", "StrongPass1!", "Dup")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.register(null, "StrongPass1!", "No")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.register(" ", "StrongPass1!", "No")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.register("shortpw", "123", "Short")).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> authUseCase.register("nullpw", null, "Short")).isInstanceOf(ValidationException.class);

        AuthUseCase disabledReg = new AuthUseCase(userRepo, hasher, fileStorage, logRepo, false);
        assertThatThrownBy(() -> disabledReg.register("x", "StrongPass1!", "X")).isInstanceOf(AuthorizationException.class);

        // Profile update with photo, replace photo, empty photo, rollback compensation, and loadProfilePhoto
        assertThat(authUseCase.loadProfilePhoto(reg)).isEmpty();
        User p1 = authUseCase.updateProfile(reg, "Nama Baru", VALID_PNG, "a.png", "image/png");
        assertThat(p1.photoPath()).isNotBlank();
        assertThat(authUseCase.loadProfilePhoto(p1)).isEqualTo(VALID_PNG);
        User p2 = authUseCase.updateProfile(p1, "Nama 2", VALID_PNG, "b.png", "image/png");
        assertThat(p2.photoPath()).isNotEqualTo(p1.photoPath());
        User p3 = authUseCase.updateProfile(p2, "Nama 3", new byte[0], null, null);
        assertThat(p3.photoPath()).isEqualTo(p2.photoPath());
        authUseCase.updateProfile(p3, "Nama 4", null, null, null);

        // Profile update compensation when save fails
        UserRepository failingUserRepo = mock(UserRepository.class);
        when(failingUserRepo.findById(p1.id())).thenReturn(java.util.Optional.of(p1));
        when(failingUserRepo.save(any())).thenThrow(new DomainException("db err"));
        AuthUseCase failAuth = new AuthUseCase(failingUserRepo, hasher, fileStorage, logRepo, true);
        assertThatThrownBy(() -> failAuth.updateProfile(p1, "Fail", VALID_PNG, "c.png", "image/png"))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> failAuth.updateProfile(p1, "FailNoFile", null, null, null))
                .isInstanceOf(DomainException.class);

        // Missing user in profile/password/photo
        User ghost = new User(9999, "ghost", "hash", "Ghost", UserRole.PRODUCTION_OPERATOR, true, null, LocalDateTime.now(), LocalDateTime.now());
        assertThatThrownBy(() -> authUseCase.updateProfile(ghost, "X", null, null, null)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> authUseCase.changePassword(ghost, "x", "NewPass123!")).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> authUseCase.loadProfilePhoto(ghost)).isInstanceOf(EntityNotFoundException.class);

        // Password change
        assertThatThrownBy(() -> authUseCase.changePassword(reg, "wrong", "NewPass123!")).isInstanceOf(ValidationException.class);
        authUseCase.changePassword(reg, "StrongPass1!", "NewStrong2!");
        assertThat(authUseCase.login("newop", "NewStrong2!").id()).isEqualTo(reg.id());

        // Blank photoPath branch
        User blankPhotoUser = userRepo.save(new User(reg.id(), reg.username(), reg.passwordHash(), reg.fullName(),
                reg.role(), true, "   ", reg.createdAt(), LocalDateTime.now()));
        assertThat(authUseCase.loadProfilePhoto(blankPhotoUser)).isEmpty();

        // User management & AccessGuard
        assertThat(userMgmtUseCase.listAll(admin)).hasSize(4);
        assertThat(userMgmtUseCase.listActiveOperatorsAndStaff(qc)).hasSize(4);
        assertThatThrownBy(() -> userMgmtUseCase.listAll(operator)).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> userMgmtUseCase.listAll(null)).isInstanceOf(AuthorizationException.class);

        assertThatThrownBy(() -> userMgmtUseCase.createUser(admin, "admin", "StrongPass1!", "Dup", UserRole.ADMIN)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> userMgmtUseCase.createUser(admin, null, "StrongPass1!", "X", UserRole.ADMIN)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> userMgmtUseCase.createUser(admin, " ", "StrongPass1!", "X", UserRole.ADMIN)).isInstanceOf(ValidationException.class);

        assertThatThrownBy(() -> userMgmtUseCase.updateUser(admin, 9999, "X", UserRole.ADMIN, true)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> userMgmtUseCase.updateUser(admin, admin.id(), "Admin", UserRole.ADMIN, false)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> userMgmtUseCase.updateUser(admin, admin.id(), "Admin", UserRole.QC_INSPECTOR, true)).isInstanceOf(ValidationException.class);
        userMgmtUseCase.updateUser(admin, admin.id(), "Admin Utama 2", UserRole.ADMIN, true);

        User deactivated = userMgmtUseCase.updateUser(admin, reg.id(), "Deact", UserRole.PRODUCTION_OPERATOR, false);
        assertThatThrownBy(() -> authUseCase.login("newop", "NewStrong2!")).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> AccessGuard.requireAuthenticated(deactivated)).isInstanceOf(AuthorizationException.class);

        userMgmtUseCase.resetPassword(admin, operator.id(), "ResetPass123!");
        assertThat(authUseCase.login("op1", "ResetPass123!").id()).isEqualTo(operator.id());
        assertThatThrownBy(() -> userMgmtUseCase.resetPassword(admin, 9999, "ResetPass123!")).isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    void productDefectCategoryOrderAndBatchUseCases() {
        // Products
        Product p1 = productUseCase.create(admin, "SKU-1", "Kaos Polo", "Kaos", "Desc");
        Product p2 = productUseCase.create(admin, "SKU-2", "Jaket Bomber", "Jaket", "Desc");
        assertThat(productUseCase.search(qc, "polo", true, "name", true)).hasSize(1);
        assertThat(productUseCase.listActive(operator)).hasSize(2);
        assertThat(productUseCase.getById(qc, p1.id()).sku()).isEqualTo("SKU-1");
        assertThatThrownBy(() -> productUseCase.getById(qc, 9999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> productUseCase.create(admin, "SKU-1", "Dup", "Kaos", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> productUseCase.create(qc, "SKU-3", "No", "Kaos", null)).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> productUseCase.update(admin, 9999, "X", "X", "X", null, true)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> productUseCase.update(admin, p1.id(), "SKU-2", "Dup", "Kaos", null, true)).isInstanceOf(ValidationException.class);
        productUseCase.update(admin, p1.id(), "SKU-1", "Kaos Polo V2", "Kaos", "D2", true);
        Product inactiveProd = productUseCase.update(admin, p2.id(), "SKU-2", "Jaket", "Jaket", null, false);

        // Defect Categories
        assertThat(categoryUseCase.listAll(qc)).hasSize(8);
        assertThat(categoryUseCase.listActive(operator)).hasSize(8);
        DefectCategory cNew = categoryUseCase.create(admin, "ZIP", "Resleting Macet", "desc");
        assertThatThrownBy(() -> categoryUseCase.create(admin, "ZIP", "Other", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> categoryUseCase.create(admin, "ZIP2", "Resleting Macet", null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> categoryUseCase.update(admin, 9999, "A", "B", null, true)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> categoryUseCase.update(admin, cNew.id(), "SEAM", "Other", null, true)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> categoryUseCase.update(admin, cNew.id(), "ZIP", "Jahitan", null, true)).isInstanceOf(ValidationException.class);
        categoryUseCase.update(admin, cNew.id(), "ZIP", "Resleting", "d2", true);
        categoryUseCase.delete(admin, cNew.id());
        assertThatThrownBy(() -> categoryUseCase.delete(admin, 9999)).isInstanceOf(EntityNotFoundException.class);

        // Production Orders
        ProductionOrder o1 = orderUseCase.create(admin, "PO-01", p1.id(), "CUST", 500, LocalDate.of(2026, 8, 1), null, "note");
        assertThat(o1.status()).isEqualTo(ProductionOrderStatus.DRAFT);
        assertThat(orderUseCase.listAll(qc)).hasSize(1);
        assertThat(orderUseCase.getById(qc, o1.id()).orderNumber()).isEqualTo("PO-01");
        assertThatThrownBy(() -> orderUseCase.getById(qc, 9999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> orderUseCase.create(admin, "PO-02", 9999, null, 10, null, ProductionOrderStatus.PLANNED, null))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> orderUseCase.create(admin, "PO-02", inactiveProd.id(), null, 10, null, ProductionOrderStatus.PLANNED, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> orderUseCase.create(admin, "PO-02", p1.id(), null, 10, null, ProductionOrderStatus.COMPLETED, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> orderUseCase.create(admin, "PO-02", p1.id(), null, 10, null, ProductionOrderStatus.CANCELLED, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> orderUseCase.create(admin, "PO-01", p1.id(), null, 10, null, ProductionOrderStatus.PLANNED, null))
                .isInstanceOf(ValidationException.class);

        // Cannot delete product used in order, can delete unused product
        assertThatThrownBy(() -> productUseCase.delete(admin, p1.id())).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> productUseCase.delete(admin, 9999)).isInstanceOf(EntityNotFoundException.class);
        productUseCase.delete(admin, inactiveProd.id());

        orderUseCase.update(admin, o1.id(), "CUST-2", 600, LocalDate.of(2026, 8, 5), "upd");
        assertThatThrownBy(() -> orderUseCase.update(admin, 9999, null, 10, null, null)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> orderUseCase.changeStatus(admin, 9999, ProductionOrderStatus.PLANNED)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> orderUseCase.changeStatus(admin, o1.id(), ProductionOrderStatus.COMPLETED)).isInstanceOf(ValidationException.class);
        orderUseCase.changeStatus(admin, o1.id(), ProductionOrderStatus.PLANNED);
        orderUseCase.changeStatus(admin, o1.id(), ProductionOrderStatus.IN_PROGRESS);

        ProductionOrder oCancelled = orderUseCase.create(admin, "PO-CAN", p1.id(), null, 50, null, ProductionOrderStatus.DRAFT, null);
        orderUseCase.changeStatus(admin, oCancelled.id(), ProductionOrderStatus.CANCELLED);
        assertThatThrownBy(() -> orderUseCase.update(admin, oCancelled.id(), null, 60, null, null)).isInstanceOf(ValidationException.class);
        orderUseCase.delete(admin, oCancelled.id());
        assertThatThrownBy(() -> orderUseCase.delete(admin, 9999)).isInstanceOf(EntityNotFoundException.class);

        // Production Batches
        ProductionBatch b1 = batchUseCase.create(admin, "BATCH-01", o1.id(), 300, "first");
        assertThat(batchUseCase.listAll(qc)).hasSize(1);
        assertThat(batchUseCase.listByOrder(qc, o1.id())).hasSize(1);
        assertThat(batchUseCase.getById(qc, b1.id()).batchCode()).isEqualTo("BATCH-01");
        assertThatThrownBy(() -> batchUseCase.getById(qc, 9999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> batchUseCase.create(admin, "BATCH-01", o1.id(), 100, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> batchUseCase.create(admin, "BATCH-X", 9999, 100, null)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> orderUseCase.delete(admin, o1.id())).isInstanceOf(ValidationException.class);

        // Batch progress by operator + status transitions + reopen by admin
        assertThatThrownBy(() -> batchUseCase.updateProgress(qc, b1.id(), 50, ProductionBatchStatus.IN_PROGRESS, null))
                .isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> batchUseCase.updateProgress(operator, 9999, 50, ProductionBatchStatus.IN_PROGRESS, null))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> batchUseCase.updateProgress(operator, b1.id(), 50, ProductionBatchStatus.COMPLETED, null))
                .isInstanceOf(ValidationException.class);

        ProductionBatch bProg = batchUseCase.updateProgress(operator, b1.id(), 0, null, "stay planned");
        assertThat(bProg.startedAt()).isNull();
        bProg = batchUseCase.updateProgress(operator, b1.id(), 50, null, "started via qty");
        assertThat(bProg.startedAt()).isNotNull();
        bProg = batchUseCase.updateProgress(operator, b1.id(), 150, ProductionBatchStatus.IN_PROGRESS, "sewing");
        bProg = batchUseCase.updateProgress(operator, b1.id(), 200, ProductionBatchStatus.READY_FOR_INSPECTION, "ready");
        bProg = batchUseCase.updateProgress(admin, b1.id(), 300, ProductionBatchStatus.COMPLETED, "done");
        assertThat(bProg.completedAt()).isNotNull();
        assertThatThrownBy(() -> batchUseCase.updateProgress(operator, b1.id(), 300, ProductionBatchStatus.READY_FOR_INSPECTION, null))
                .isInstanceOf(ValidationException.class);
        batchUseCase.updateProgress(admin, b1.id(), 300, ProductionBatchStatus.READY_FOR_INSPECTION, "reopened");

        // Batch on completed/cancelled order
        ProductionOrder oDone = orderUseCase.create(admin, "PO-DONE", p1.id(), null, 50, null, ProductionOrderStatus.IN_PROGRESS, null);
        orderUseCase.changeStatus(admin, oDone.id(), ProductionOrderStatus.COMPLETED);
        assertThatThrownBy(() -> orderUseCase.update(admin, oDone.id(), null, 50, null, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> batchUseCase.create(admin, "B-DONE", oDone.id(), 50, null)).isInstanceOf(ValidationException.class);
        ProductionOrder oCan2 = orderUseCase.create(admin, "PO-CAN2", p1.id(), null, 50, null, ProductionOrderStatus.DRAFT, null);
        orderUseCase.changeStatus(admin, oCan2.id(), ProductionOrderStatus.CANCELLED);
        assertThatThrownBy(() -> batchUseCase.create(admin, "B-CAN2", oCan2.id(), 50, null)).isInstanceOf(ValidationException.class);

        // Delete batch without inspections
        ProductionBatch bDel = batchUseCase.create(admin, "BATCH-DEL", o1.id(), 50, null);
        batchUseCase.updateProgress(operator, bDel.id(), 0, ProductionBatchStatus.IN_PROGRESS, "started via status");
        batchUseCase.delete(admin, bDel.id());
        assertThatThrownBy(() -> batchUseCase.delete(admin, 9999)).isInstanceOf(EntityNotFoundException.class);

        // Verify DatabaseConfig + AppConfig beans not called above
        AppConfig ac = new AppConfig();
        DatabaseConfig dc = new DatabaseConfig("Asia/Jakarta");
        assertThat(ac.aiService(false, "", "", "m", 10, 0, "v1").isEnabled()).isFalse();
        assertThat(dc.getAppZoneId().getId()).isEqualTo("Asia/Jakarta");
    }
}
