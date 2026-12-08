package org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc;

import org.delcom.ifs25003springbootdefectwise.domain.entity.*;
import org.delcom.ifs25003springbootdefectwise.domain.enums.*;
import org.delcom.ifs25003springbootdefectwise.domain.exception.DomainException;
import org.delcom.ifs25003springbootdefectwise.domain.port.PasswordHasher;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.*;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class JdbcRepositoriesIntegrationTest {

    private HikariDataSource dataSource;
    private JdbcTransactionManager txManager;
    private JdbcHelper jdbc;
    private JdbcUserRepository userRepo;
    private JdbcProductRepository productRepo;
    private JdbcProductionOrderRepository orderRepo;
    private JdbcProductionBatchRepository batchRepo;
    private JdbcDefectCategoryRepository categoryRepo;
    private JdbcInspectionRepository inspectionRepo;
    private JdbcInspectionFindingRepository findingRepo;
    private JdbcCorrectiveActionRepository actionRepo;
    private JdbcAiAnalysisRepository aiRepo;
    private JdbcActivityLogRepository logRepo;
    private JdbcAnalyticsRepository analyticsRepo;

    @BeforeEach
    void setUp() {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl("jdbc:h2:mem:dw_" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");
        cfg.setUsername("sa");
        cfg.setPassword("");
        cfg.setMaximumPoolSize(4);
        cfg.setMinimumIdle(1);
        dataSource = new HikariDataSource(cfg);

        txManager = new JdbcTransactionManager(dataSource);
        jdbc = new JdbcHelper(txManager);
        new SchemaInitializer(jdbc).initialize();

        userRepo = new JdbcUserRepository(jdbc);
        productRepo = new JdbcProductRepository(jdbc);
        orderRepo = new JdbcProductionOrderRepository(jdbc);
        batchRepo = new JdbcProductionBatchRepository(jdbc);
        categoryRepo = new JdbcDefectCategoryRepository(jdbc);
        inspectionRepo = new JdbcInspectionRepository(jdbc);
        findingRepo = new JdbcInspectionFindingRepository(jdbc);
        actionRepo = new JdbcCorrectiveActionRepository(jdbc);
        aiRepo = new JdbcAiAnalysisRepository(jdbc);
        logRepo = new JdbcActivityLogRepository(jdbc);
        analyticsRepo = new JdbcAnalyticsRepository(jdbc);
    }

    @AfterEach
    void tearDown() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void schemaInitializerIsIdempotentAndHandlesErrors() {
        // Second run must be idempotent
        new SchemaInitializer(jdbc).initialize();

        assertThatThrownBy(() -> new SchemaInitializer(jdbc, "does-not-exist.sql").initialize())
                .isInstanceOf(DomainException.class);

        SchemaInitializer failingRead = new SchemaInitializer(jdbc, "schema.sql") {
            @Override
            InputStream openResource() {
                return new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("boom");
                    }
                };
            }
        };
        assertThatThrownBy(failingRead::initialize).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> jdbc.executeScript("CREATE TABLE BAD SYNTAX"))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void dataSeederIsIdempotentAcrossModes() {
        PasswordHasher fakeHasher = new PasswordHasher() {
            @Override
            public String hash(String rawPassword) {
                return "HASH:" + rawPassword;
            }

            @Override
            public boolean matches(String rawPassword, String encodedHash) {
                return encodedHash.equals("HASH:" + rawPassword);
            }
        };

        // Case 1: no root password and no admin yet, demo=true (no admin so demo skipped)
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                null, null, null, true).seed();
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                " ", " ", " ", true).seed();
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                "admin", "", "", true).seed();
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                "admin", null, "", true).seed();
        assertThat(categoryRepo.findAll()).hasSize(8);
        assertThat(userRepo.findAll()).isEmpty();

        // Case 2: seed root admin with blank full name + demo=false
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                "admin", "Secret123!", " ", false).seed();
        assertThat(userRepo.findByUsername("admin")).isPresent()
                .get().extracting(User::fullName).isEqualTo("System Administrator");

        // Case 3: seed with null full name for second user & demo=true twice (idempotent!)
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                "admin2", "Secret123!", null, true).seed();
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                "admin", "Secret123!", "Custom Admin", true).seed();
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                "admin3", "Secret123!", "Third Admin", false).seed();
        // Existing admin when rootUsername blank
        new DataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, fakeHasher,
                "", "x", "x", true).seed();

        assertThat(categoryRepo.findAll()).hasSize(8);
        assertThat(productRepo.findAll()).hasSize(1);
        assertThat(orderRepo.findAll()).hasSize(1);
        assertThat(batchRepo.findAll()).hasSize(1);
    }

    @Test
    void fullCrudSearchFiltersTransactionsAndAnalytics() {
        LocalDateTime now = LocalDateTime.of(2026, 6, 10, 9, 0);

        // 1. Users CRUD
        User admin = userRepo.save(new User(null, "admin", "hash", "Admin", UserRole.ADMIN, true, null, null, null));
        User qc = userRepo.save(new User(null, "qc1", "hash", "QC One", UserRole.QC_INSPECTOR, true, "p.png", now, now));
        User op = userRepo.save(new User(null, "op1", "hash", "Operator One", UserRole.PRODUCTION_OPERATOR, true, null, now, now));
        User tempUser = userRepo.save(new User(null, "temp", "hash", "Temp", UserRole.PRODUCTION_OPERATOR, true, null, now, now));
        assertThat(userRepo.findById(admin.id())).isPresent();
        assertThat(userRepo.findById(9999)).isEmpty();
        assertThat(userRepo.findByRole(UserRole.QC_INSPECTOR)).hasSize(1);
        assertThat(userRepo.findAll()).hasSize(4);
        User updatedAdmin = userRepo.save(new User(admin.id(), "admin", "hash2", "Admin Updated", UserRole.ADMIN, true, "a.png", admin.createdAt(), null));
        assertThat(updatedAdmin.fullName()).isEqualTo("Admin Updated");
        assertThat(userRepo.save(updatedAdmin.withProfile("Admin 2", null, now)).fullName()).isEqualTo("Admin 2");
        assertThat(userRepo.deleteById(tempUser.id())).isTrue();
        assertThat(userRepo.deleteById(9999)).isFalse();

        // 2. Products CRUD + search/sort allowlist
        Product p1 = productRepo.save(new Product(null, "SKU-A", "Kaos Polos", "Kaos", "desc", true, null, null));
        Product p2 = productRepo.save(new Product(null, "SKU-B", "Jaket Denim", "Jaket", null, false, now, now));
        Product pTemp = productRepo.save(new Product(null, "SKU-T", "Temp", "Kaos", null, true, now, now));
        assertThat(productRepo.findById(p1.id())).isPresent();
        assertThat(productRepo.findBySku("sku-a")).isPresent();
        assertThat(productRepo.findAllActive()).hasSize(2);
        assertThat(productRepo.findAll()).hasSize(3);
        assertThat(productRepo.search("polos", true, "sku", true)).hasSize(1);
        assertThat(productRepo.search(" ", false, "invalid_col; DROP TABLE products", false)).hasSize(1);
        assertThat(productRepo.search(null, null, null, true)).hasSize(3);
        Product p1Upd = productRepo.save(new Product(p1.id(), "SKU-A", "Kaos Combed", "Kaos", "d2", true, p1.createdAt(), null));
        assertThat(p1Upd.name()).isEqualTo("Kaos Combed");
        assertThat(productRepo.save(new Product(p1.id(), "SKU-A", "Kaos Combed 2", "Kaos", "d2", true, p1.createdAt(), now)).name()).isEqualTo("Kaos Combed 2");
        assertThat(productRepo.deleteById(pTemp.id())).isTrue();
        assertThat(productRepo.deleteById(9999)).isFalse();

        // 3. Production Orders CRUD
        ProductionOrder o1 = orderRepo.save(new ProductionOrder(null, "PO-1", p1.id(), "CUST", 500, LocalDate.of(2026, 7, 1),
                ProductionOrderStatus.IN_PROGRESS, "note", admin.id(), null, null));
        ProductionOrder oTemp = orderRepo.save(new ProductionOrder(null, "PO-T", p1.id(), null, 100, null,
                ProductionOrderStatus.DRAFT, null, admin.id(), now, now));
        assertThat(orderRepo.findById(o1.id())).isPresent();
        assertThat(orderRepo.findByOrderNumber("po-1")).isPresent();
        assertThat(orderRepo.findByProductId(p1.id())).hasSize(2);
        assertThat(orderRepo.countByProductId(p1.id())).isEqualTo(2);
        assertThat(orderRepo.findAll()).hasSize(2);
        orderRepo.save(new ProductionOrder(o1.id(), "PO-1", p1.id(), "CUST2", 600, LocalDate.of(2026, 7, 2),
                ProductionOrderStatus.IN_PROGRESS, "n2", admin.id(), o1.createdAt(), null));
        orderRepo.save(new ProductionOrder(o1.id(), "PO-1", p1.id(), "CUST2", 600, LocalDate.of(2026, 7, 2),
                ProductionOrderStatus.IN_PROGRESS, "n2", admin.id(), o1.createdAt(), now));
        assertThat(orderRepo.deleteById(oTemp.id())).isTrue();
        assertThat(orderRepo.deleteById(9999)).isFalse();

        // 4. Production Batches CRUD
        ProductionBatch b1 = batchRepo.save(new ProductionBatch(null, "B-01", o1.id(), 500, 200,
                ProductionBatchStatus.READY_FOR_INSPECTION, now, null, "ready", null, null));
        ProductionBatch bTemp = batchRepo.save(new ProductionBatch(null, "B-T", o1.id(), 100, 0,
                ProductionBatchStatus.PLANNED, null, null, null, now, now));
        assertThat(batchRepo.findById(b1.id())).isPresent();
        assertThat(batchRepo.findByBatchCode("b-01")).isPresent();
        assertThat(batchRepo.findByProductionOrderId(o1.id())).hasSize(2);
        assertThat(batchRepo.countByProductionOrderId(o1.id())).isEqualTo(2);
        assertThat(batchRepo.findAll()).hasSize(2);
        batchRepo.save(new ProductionBatch(b1.id(), "B-01", o1.id(), 500, 250,
                ProductionBatchStatus.READY_FOR_INSPECTION, now, null, "upd", b1.createdAt(), null));
        batchRepo.save(new ProductionBatch(b1.id(), "B-01", o1.id(), 500, 250,
                ProductionBatchStatus.READY_FOR_INSPECTION, now, null, "upd2", b1.createdAt(), now));
        assertThat(batchRepo.deleteById(bTemp.id())).isTrue();
        assertThat(batchRepo.deleteById(9999)).isFalse();

        // 5. Defect Categories CRUD
        DefectCategory cat1 = categoryRepo.save(new DefectCategory(null, "SEAM", "Jahitan", "desc", true, null, null));
        DefectCategory cat2 = categoryRepo.save(new DefectCategory(null, "STAIN", "Noda", null, false, now, now));
        DefectCategory catTemp = categoryRepo.save(new DefectCategory(null, "TMP", "Temp", null, true, now, now));
        assertThat(categoryRepo.findById(cat1.id())).isPresent();
        assertThat(categoryRepo.findByCode("seam")).isPresent();
        assertThat(categoryRepo.findByName("jahitan")).isPresent();
        assertThat(categoryRepo.findAllActive()).hasSize(2);
        assertThat(categoryRepo.findAll()).hasSize(3);
        assertThat(categoryRepo.isUsedInFindings(cat1.id())).isFalse();
        categoryRepo.save(new DefectCategory(cat1.id(), "SEAM", "Jahitan Rapi", "d2", true, cat1.createdAt(), null));
        categoryRepo.save(new DefectCategory(cat1.id(), "SEAM", "Jahitan", "d2", true, cat1.createdAt(), now));
        assertThat(categoryRepo.deleteById(catTemp.id())).isTrue();
        assertThat(categoryRepo.deleteById(9999)).isFalse();

        // 6. Inspections & Findings CRUD + Atomic Transaction Commit & Rollback
        Inspection i1 = txManager.executeInTransaction(() -> {
            // Reentrant tx check
            return txManager.executeInTransaction(() -> {
                Inspection saved = inspectionRepo.save(new Inspection(null, b1.id(), qc.id(), InspectionType.FINAL,
                        InspectionStatus.SUBMITTED, 100, 82, 12, 6, "ok", null, null, null));
                findingRepo.save(new InspectionFinding(null, saved.id(), cat1.id(), 10, DefectSeverity.HIGH, "Jahitan lepas", "ev.png", null));
                return saved;
            });
        });
        assertThat(categoryRepo.isUsedInFindings(cat1.id())).isTrue();

        // Rollback check: insert inspection then fail mid-transaction
        assertThatThrownBy(() -> txManager.executeInTransaction(() -> {
            inspectionRepo.save(new Inspection(null, b1.id(), qc.id(), InspectionType.INITIAL,
                    InspectionStatus.DRAFT, 20, 20, 0, 0, null, now, now, now));
            throw new IllegalStateException("force rollback");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(inspectionRepo.countByBatchId(b1.id())).isEqualTo(1);

        Inspection iTemp = inspectionRepo.save(new Inspection(null, b1.id(), qc.id(), InspectionType.IN_PROCESS,
                InspectionStatus.DRAFT, 50, 45, 3, 2, "draft", now, now, now));
        assertThat(inspectionRepo.findById(i1.id())).isPresent();
        assertThat(inspectionRepo.findAll()).hasSize(2);
        assertThat(inspectionRepo.findByBatchId(b1.id())).hasSize(2);
        assertThat(inspectionRepo.findFiltered(null)).hasSize(2);
        assertThat(inspectionRepo.findFiltered(new InspectionFilter(
                LocalDate.of(2020, 1, 1), LocalDate.of(2030, 12, 31), p1.id(), b1.id()))).hasSize(2);
        inspectionRepo.save(new Inspection(iTemp.id(), b1.id(), qc.id(), InspectionType.IN_PROCESS,
                InspectionStatus.REVIEWED, 50, 45, 3, 2, "upd", now, iTemp.createdAt(), null));
        inspectionRepo.save(new Inspection(iTemp.id(), b1.id(), qc.id(), InspectionType.IN_PROCESS,
                InspectionStatus.REVIEWED, 50, 45, 3, 2, "upd2", now, iTemp.createdAt(), now));

        List<InspectionFinding> findings = findingRepo.findByInspectionId(i1.id());
        assertThat(findings).hasSize(1);
        InspectionFinding f1 = findings.get(0);
        assertThat(findingRepo.findById(f1.id())).isPresent();
        assertThat(findingRepo.findAll()).hasSize(1);
        findingRepo.save(new InspectionFinding(f1.id(), i1.id(), cat1.id(), 12, DefectSeverity.CRITICAL, "Updated", "ev2.png", f1.createdAt()));
        InspectionFinding fTemp = findingRepo.save(new InspectionFinding(null, iTemp.id(), cat2.id(), 2, DefectSeverity.LOW, "Temp", null, now));
        assertThat(findingRepo.deleteById(fTemp.id())).isTrue();
        assertThat(findingRepo.deleteById(9999)).isFalse();
        findingRepo.save(new InspectionFinding(null, iTemp.id(), cat2.id(), 2, DefectSeverity.LOW, "Temp2", null, now));
        findingRepo.deleteByInspectionId(iTemp.id());
        assertThat(findingRepo.findByInspectionId(iTemp.id())).isEmpty();
        assertThat(inspectionRepo.deleteById(iTemp.id())).isTrue();
        assertThat(inspectionRepo.deleteById(9999)).isFalse();

        // 7. Corrective Actions CRUD
        CorrectiveAction ca1 = actionRepo.save(new CorrectiveAction(null, i1.id(), f1.id(), "Fix seam", "Adjust tension",
                "Check machine", op.id(), LocalDate.of(2026, 6, 1), CorrectiveActionStatus.OPEN, null, null,
                qc.id(), null, null, null, null));
        CorrectiveAction caTemp = actionRepo.save(new CorrectiveAction(null, i1.id(), null, "Temp", "Desc",
                null, op.id(), null, CorrectiveActionStatus.CLOSED, "done", "ok",
                qc.id(), qc.id(), now, now, now));
        assertThat(actionRepo.findById(ca1.id())).isPresent();
        assertThat(actionRepo.findAll()).hasSize(2);
        assertThat(actionRepo.findByInspectionId(i1.id())).hasSize(2);
        assertThat(actionRepo.findByAssignedTo(op.id())).hasSize(2);
        assertThat(actionRepo.findByStatus(CorrectiveActionStatus.OPEN)).hasSize(1);
        actionRepo.save(new CorrectiveAction(ca1.id(), i1.id(), f1.id(), "Fix seam 2", "Desc", "Plan", op.id(),
                LocalDate.of(2026, 6, 1), CorrectiveActionStatus.IN_PROGRESS, "wip", null, qc.id(), null, null, ca1.createdAt(), null));
        actionRepo.save(new CorrectiveAction(ca1.id(), i1.id(), f1.id(), "Fix seam 2", "Desc", "Plan", op.id(),
                LocalDate.of(2026, 6, 1), CorrectiveActionStatus.IN_PROGRESS, "wip", null, qc.id(), qc.id(), now, ca1.createdAt(), now));
        assertThat(actionRepo.deleteById(caTemp.id())).isTrue();
        assertThat(actionRepo.deleteById(9999)).isFalse();

        // 8. AI Analyses CRUD
        AiAnalysis ai1 = aiRepo.save(new AiAnalysis(null, i1.id(), qc.id(), null, "openai-compatible", "gpt-4o-mini",
                "v1", "{\"summary\":\"ok\"}", AiAnalysisStatus.GENERATED, null, null, null));
        AiAnalysis aiTemp = aiRepo.save(new AiAnalysis(null, i1.id(), qc.id(), qc.id(), "openai-compatible", "gpt-4o-mini",
                "v1", null, AiAnalysisStatus.FAILED, "AI_TIMEOUT", now, now));
        assertThat(aiRepo.findById(ai1.id())).isPresent();
        assertThat(aiRepo.findAll()).hasSize(2);
        assertThat(aiRepo.findByInspectionId(i1.id())).hasSize(2);
        aiRepo.save(new AiAnalysis(ai1.id(), i1.id(), qc.id(), admin.id(), ai1.provider(), ai1.model(),
                ai1.promptVersion(), ai1.resultJson(), AiAnalysisStatus.APPROVED, null, ai1.createdAt(), now));
        assertThat(aiRepo.deleteById(aiTemp.id())).isTrue();
        assertThat(aiRepo.deleteById(9999)).isFalse();

        // 9. Activity Logs
        ActivityLog l1 = logRepo.save(new ActivityLog(null, admin.id(), "USER", admin.id(), "LOGIN", "ok", null));
        logRepo.save(new ActivityLog(null, null, "SYSTEM", null, "SEED", "ok", now));
        assertThat(l1.id()).isNotNull();
        assertThat(logRepo.findRecent(10)).hasSize(2);

        // 10. Analytics Repository
        InspectionFilter emptyFilter = new InspectionFilter(null, null, null, null);
        assertThat(analyticsRepo.countActiveProducts()).isEqualTo(1);
        assertThat(analyticsRepo.countActiveOrders()).isEqualTo(1);
        assertThat(analyticsRepo.countActiveBatches()).isEqualTo(1);
        assertThat(analyticsRepo.countInspections(emptyFilter)).isEqualTo(1);
        QualityMetrics agg = analyticsRepo.aggregateQualityMetrics(emptyFilter);
        assertThat(agg.totalInspected()).isEqualTo(100);
        assertThat(agg.totalAccepted()).isEqualTo(82);
        long[] fa = analyticsRepo.countFindingsAndAffected(emptyFilter);
        assertThat(fa).containsExactly(1L, 12L);
        assertThat(analyticsRepo.findTopDefectCategories(emptyFilter, 5)).hasSize(1);
        assertThat(analyticsRepo.findInspectionTrend(emptyFilter)).hasSize(1);
        assertThat(analyticsRepo.countOpenAndOverdueActions(LocalDate.of(2026, 6, 10), null)).containsExactly(1L, 1L);
        assertThat(analyticsRepo.countOpenAndOverdueActions(LocalDate.of(2026, 6, 10), op.id())).containsExactly(1L, 1L);
        assertThat(analyticsRepo.findHistoricalProductMetrics(p1.id(), null)).hasSize(1);
        assertThat(analyticsRepo.findHistoricalProductMetrics(p1.id(), i1.id())).isEmpty();
    }

    @Test
    void jdbcHelperAndTransactionManagerHandleSqlErrorsCleanly() throws SQLException {
        DataSource brokenDs = mock(DataSource.class);
        when(brokenDs.getConnection()).thenThrow(new SQLException("cannot connect"));
        JdbcTransactionManager brokenTx = new JdbcTransactionManager(brokenDs);
        JdbcHelper brokenJdbc = new JdbcHelper(brokenTx);

        assertThatThrownBy(() -> brokenTx.executeInTransaction(() -> "x"))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> brokenJdbc.update("SELECT 1", ps -> {}))
                .isInstanceOf(DomainException.class);

        // No generated key path
        assertThatThrownBy(() -> jdbc.insertAndReturnId("UPDATE users SET is_active = TRUE WHERE id = -1", ps -> {}))
                .isInstanceOf(DomainException.class);

        // SQLException inside query while connection is open
        assertThatThrownBy(() -> jdbc.queryOne("SELECT * FROM non_existent_table", ps -> {}, rs -> rs.getInt(1)))
                .isInstanceOf(DomainException.class);

        // Verify null helpers
        assertThat(JdbcHelper.toTimestamp(null)).isNull();
        assertThat(JdbcHelper.toLocalDateTime(null)).isNull();
        assertThat(JdbcHelper.toDate(null)).isNull();
        assertThat(JdbcHelper.toLocalDate(null)).isNull();

        // Broken connection inside transaction
        Connection mockConn = mock(Connection.class);
        when(mockConn.getAutoCommit()).thenReturn(true);
        doThrow(new SQLException("commit fail")).when(mockConn).commit();
        DataSource ds2 = mock(DataSource.class);
        when(ds2.getConnection()).thenReturn(mockConn);
        JdbcTransactionManager tx2 = new JdbcTransactionManager(ds2);
        assertThatThrownBy(() -> tx2.executeInTransaction(() -> "ok"))
                .isInstanceOf(DomainException.class);
    }
}
