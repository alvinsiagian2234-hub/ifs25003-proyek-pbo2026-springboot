package org.delcom.ifs25003springbootdefectwise.usecase;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.delcom.ifs25003springbootdefectwise.adapter.repository.jdbc.*;
import org.delcom.ifs25003springbootdefectwise.config.AppConfig;
import org.delcom.ifs25003springbootdefectwise.config.DatabaseConfig;
import org.delcom.ifs25003springbootdefectwise.domain.entity.*;
import org.delcom.ifs25003springbootdefectwise.domain.enums.*;
import org.delcom.ifs25003springbootdefectwise.domain.exception.*;
import org.delcom.ifs25003springbootdefectwise.domain.port.AiService;
import org.delcom.ifs25003springbootdefectwise.domain.port.FileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.port.PasswordHasher;
import org.delcom.ifs25003springbootdefectwise.domain.repository.*;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.*;
import org.delcom.ifs25003springbootdefectwise.usecase.ai.AiAnalysisUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.analytics.DashboardAnalyticsUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.auth.UserManagementUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.correctiveaction.CorrectiveActionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.defect.DefectCategoryUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.inspection.InspectionUseCase.FindingCommand;
import org.delcom.ifs25003springbootdefectwise.usecase.product.ProductUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionBatchUseCase;
import org.delcom.ifs25003springbootdefectwise.usecase.production.ProductionOrderUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InspectionCorrectiveActionAnalyticsAiUseCasesTest {

    private static final byte[] VALID_PNG = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2};

    @TempDir
    Path tempDir;

    private HikariDataSource ds;
    private InspectionRepository inspectionRepo;
    private InspectionFindingRepository findingRepo;
    private ProductionBatchRepository batchRepo;
    private ProductionOrderRepository orderRepo;
    private ProductRepository productRepo;
    private DefectCategoryRepository categoryRepo;
    private CorrectiveActionRepository actionRepo;
    private AiAnalysisRepository aiRepo;
    private ActivityLogRepository logRepo;
    private AnalyticsRepository analyticsRepo;
    private FileStorage fileStorage;
    private JdbcTransactionManager txManager;

    private InspectionUseCase inspectionUseCase;
    private CorrectiveActionUseCase actionUseCase;
    private DashboardAnalyticsUseCase analyticsUseCase;
    private DefectCategoryUseCase categoryUseCase;
    private ProductionBatchUseCase batchUseCase;

    private User admin;
    private User qc1;
    private User qc2;
    private User op1;
    private User op2;
    private User inactiveUser;
    private Product product;
    private ProductionOrder order;
    private ProductionBatch batch;
    private DefectCategory seamCat;
    private DefectCategory inactiveCat;

    @BeforeEach
    void setUp() {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl("jdbc:h2:mem:uc2_" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1");
        cfg.setUsername("sa");
        cfg.setPassword("");
        cfg.setMaximumPoolSize(4);
        ds = new HikariDataSource(cfg);

        AppConfig appConfig = new AppConfig();
        txManager = appConfig.jdbcTransactionManager(ds);
        JdbcHelper jdbc = appConfig.jdbcHelper(txManager);
        SchemaInitializer schema = appConfig.schemaInitializer(jdbc);
        PasswordHasher hasher = appConfig.passwordHasher();
        fileStorage = appConfig.fileStorage(tempDir.toString(), 5);

        UserRepository userRepo = appConfig.userRepository(jdbc, schema);
        productRepo = appConfig.productRepository(jdbc, schema);
        orderRepo = appConfig.productionOrderRepository(jdbc, schema);
        batchRepo = appConfig.productionBatchRepository(jdbc, schema);
        categoryRepo = appConfig.defectCategoryRepository(jdbc, schema);
        inspectionRepo = appConfig.inspectionRepository(jdbc, schema);
        findingRepo = appConfig.inspectionFindingRepository(jdbc, schema);
        actionRepo = appConfig.correctiveActionRepository(jdbc, schema);
        aiRepo = appConfig.aiAnalysisRepository(jdbc, schema);
        logRepo = appConfig.activityLogRepository(jdbc, schema);
        analyticsRepo = appConfig.analyticsRepository(jdbc, schema);

        appConfig.dataSeeder(userRepo, categoryRepo, productRepo, orderRepo, batchRepo, hasher,
                "admin", "AdminPass123!", "Admin", false);

        UserManagementUseCase userMgmt = appConfig.userManagementUseCase(userRepo, hasher, logRepo);
        ProductUseCase productUseCase = appConfig.productUseCase(productRepo, orderRepo, logRepo);
        categoryUseCase = appConfig.defectCategoryUseCase(categoryRepo, logRepo);
        ProductionOrderUseCase orderUseCase = appConfig.productionOrderUseCase(orderRepo, productRepo, batchRepo, logRepo);
        batchUseCase = appConfig.productionBatchUseCase(batchRepo, orderRepo, inspectionRepo, logRepo);
        inspectionUseCase = appConfig.inspectionUseCase(inspectionRepo, findingRepo, batchRepo, categoryRepo, fileStorage, txManager, logRepo);
        actionUseCase = appConfig.correctiveActionUseCase(actionRepo, inspectionRepo, findingRepo, userRepo, logRepo);
        analyticsUseCase = appConfig.dashboardAnalyticsUseCase(analyticsRepo, inspectionRepo, new DatabaseConfig("Asia/Jakarta"));

        admin = userRepo.findByUsername("admin").orElseThrow();
        qc1 = userMgmt.createUser(admin, "qc1", "Pass12345!", "QC 1", UserRole.QC_INSPECTOR);
        qc2 = userMgmt.createUser(admin, "qc2", "Pass12345!", "QC 2", UserRole.QC_INSPECTOR);
        op1 = userMgmt.createUser(admin, "op1", "Pass12345!", "Op 1", UserRole.PRODUCTION_OPERATOR);
        op2 = userMgmt.createUser(admin, "op2", "Pass12345!", "Op 2", UserRole.PRODUCTION_OPERATOR);
        User tmp = userMgmt.createUser(admin, "inact", "Pass12345!", "Inactive", UserRole.PRODUCTION_OPERATOR);
        inactiveUser = userMgmt.updateUser(admin, tmp.id(), "Inactive", UserRole.PRODUCTION_OPERATOR, false);

        product = productUseCase.create(admin, "SKU-KAOS", "Kaos Combed", "Kaos", "Desc");
        order = orderUseCase.create(admin, "PO-100", product.id(), null, 500, LocalDate.of(2026, 9, 1), ProductionOrderStatus.IN_PROGRESS, null);
        batch = batchUseCase.create(admin, "B-100", order.id(), 500, null);
        batch = batchUseCase.updateProgress(op1, batch.id(), 200, ProductionBatchStatus.IN_PROGRESS, "jalan");
        seamCat = categoryRepo.findByCode("SEAM").orElseThrow();
        DefectCategory stain = categoryRepo.findByCode("STAIN").orElseThrow();
        inactiveCat = categoryUseCase.update(admin, stain.id(), stain.code(), stain.name(), stain.description(), false);
    }

    @AfterEach
    void tearDown() {
        ds.close();
    }

    @Test
    void inspectionLifecycleEvidenceAndCompensation() throws Exception {
        // Create with finding + evidence image
        FindingCommand fc = new FindingCommand(seamCat.id(), 8, DefectSeverity.HIGH, "Jahitan terbuka",
                VALID_PNG, "seam.png", "image/png", null);
        Inspection insp = inspectionUseCase.create(qc1, batch.id(), InspectionType.IN_PROCESS, 100, 82, 12, 6, "catatan", List.of(fc));
        assertThat(insp.inspectionStatus()).isEqualTo(InspectionStatus.DRAFT);
        assertThat(inspectionUseCase.listFiltered(qc1, new InspectionFilter(null, null, product.id(), batch.id()))).hasSize(1);
        assertThat(inspectionUseCase.getById(qc1, insp.id()).id()).isEqualTo(insp.id());
        assertThatThrownBy(() -> inspectionUseCase.getById(qc1, 9999)).isInstanceOf(EntityNotFoundException.class);

        List<InspectionFinding> findings = inspectionUseCase.getFindings(qc1, insp.id());
        assertThat(findings).hasSize(1);
        assertThat(inspectionUseCase.loadEvidence(qc1, insp.id(), findings.get(0).id())).isEqualTo(VALID_PNG);
        assertThatThrownBy(() -> inspectionUseCase.loadEvidence(qc1, insp.id(), 9999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> inspectionUseCase.loadEvidence(qc1, 9999, findings.get(0).id())).isInstanceOf(EntityNotFoundException.class);

        // Cannot delete batch or category now that inspection/finding exists
        assertThatThrownBy(() -> batchUseCase.delete(admin, batch.id())).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> categoryUseCase.delete(admin, seamCat.id())).isInstanceOf(ValidationException.class);

        // Validation errors on create
        assertThatThrownBy(() -> inspectionUseCase.create(op1, batch.id(), InspectionType.INITIAL, 10, 10, 0, 0, null, null))
                .isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> inspectionUseCase.create(qc1, 9999, InspectionType.INITIAL, 10, 10, 0, 0, null, null))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> inspectionUseCase.create(qc1, batch.id(), InspectionType.INITIAL, 250, 250, 0, 0, null, null))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> inspectionUseCase.create(qc1, batch.id(), InspectionType.INITIAL, 10, 10, 0, 0, null,
                List.of(new FindingCommand(9999, 1, DefectSeverity.LOW, "x", null, null, null, null))))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> inspectionUseCase.create(qc1, batch.id(), InspectionType.INITIAL, 10, 10, 0, 0, null,
                List.of(new FindingCommand(inactiveCat.id(), 1, DefectSeverity.LOW, "x", null, null, null, null))))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> inspectionUseCase.create(qc1, batch.id(), InspectionType.INITIAL, 10, 10, 0, 0, null,
                List.of(new FindingCommand(seamCat.id(), 11, DefectSeverity.LOW, "x", null, null, null, null))))
                .isInstanceOf(ValidationException.class);

        // Non-inspectable batch & zero produced quantity batch
        ProductionBatch plannedBatch = batchUseCase.create(admin, "B-PLAN", order.id(), 100, null);
        assertThatThrownBy(() -> inspectionUseCase.create(qc1, plannedBatch.id(), InspectionType.INITIAL, 10, 10, 0, 0, null, null))
                .isInstanceOf(ValidationException.class);
        batchUseCase.updateProgress(op1, plannedBatch.id(), 0, ProductionBatchStatus.IN_PROGRESS, "0 produced");
        assertThatThrownBy(() -> inspectionUseCase.create(qc1, plannedBatch.id(), InspectionType.INITIAL, 10, 10, 0, 0, null, null))
                .isInstanceOf(ValidationException.class);

        // Update draft (other QC forbidden, owner & admin allowed)
        assertThatThrownBy(() -> inspectionUseCase.updateDraft(qc2, insp.id(), InspectionType.FINAL, 50, 50, 0, 0, null, null))
                .isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> inspectionUseCase.updateDraft(qc1, 9999, InspectionType.FINAL, 50, 50, 0, 0, null, null))
                .isInstanceOf(EntityNotFoundException.class);

        FindingCommand fcNoPhoto = new FindingCommand(seamCat.id(), 5, DefectSeverity.MEDIUM, "Revisi temuan",
                new byte[0], null, null, null);
        inspectionUseCase.updateDraft(qc1, insp.id(), InspectionType.FINAL, 100, 85, 10, 5, "upd", List.of(fcNoPhoto));
        InspectionFinding updatedFinding = inspectionUseCase.getFindings(qc1, insp.id()).get(0);
        assertThatThrownBy(() -> inspectionUseCase.loadEvidence(qc1, insp.id(), updatedFinding.id()))
                .isInstanceOf(EntityNotFoundException.class);

        // Blank evidencePath branch
        InspectionFinding blankEv = findingRepo.save(new InspectionFinding(updatedFinding.id(), insp.id(), seamCat.id(),
                5, DefectSeverity.MEDIUM, "Revisi", "  ", updatedFinding.createdAt()));
        assertThatThrownBy(() -> inspectionUseCase.loadEvidence(qc1, insp.id(), blankEv.id()))
                .isInstanceOf(EntityNotFoundException.class);

        // Admin can also edit draft & submit
        inspectionUseCase.updateDraft(admin, insp.id(), InspectionType.FINAL, 100, 85, 10, 5, "admin upd", null);
        assertThatThrownBy(() -> inspectionUseCase.submit(qc2, insp.id())).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> inspectionUseCase.submit(qc1, 9999)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> inspectionUseCase.review(qc1, insp.id())).isInstanceOf(ValidationException.class);

        Inspection submitted = inspectionUseCase.submit(qc1, insp.id());
        assertThat(submitted.inspectionStatus()).isEqualTo(InspectionStatus.SUBMITTED);
        assertThatThrownBy(() -> inspectionUseCase.submit(qc1, insp.id())).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> inspectionUseCase.updateDraft(admin, insp.id(), InspectionType.FINAL, 100, 85, 10, 5, null, null))
                .isInstanceOf(ValidationException.class);

        Inspection reviewed = inspectionUseCase.review(qc2, insp.id());
        assertThat(reviewed.inspectionStatus()).isEqualTo(InspectionStatus.REVIEWED);
        assertThatThrownBy(() -> inspectionUseCase.review(admin, 9999)).isInstanceOf(EntityNotFoundException.class);

        // Admin submit path on another draft
        Inspection draft2 = inspectionUseCase.create(qc1, batch.id(), InspectionType.RE_INSPECTION, 20, 20, 0, 0, null, null);
        assertThat(inspectionUseCase.submit(admin, draft2.id()).inspectionStatus()).isEqualTo(InspectionStatus.SUBMITTED);

        // File compensation on DB failure during create & updateDraft
        InspectionFindingRepository failingFindingRepo = mock(InspectionFindingRepository.class);
        when(failingFindingRepo.save(any())).thenThrow(new DomainException("simulated db error"));
        InspectionUseCase failingUc = new InspectionUseCase(inspectionRepo, failingFindingRepo, batchRepo, categoryRepo,
                fileStorage, txManager, logRepo);

        long filesBefore = Files.list(tempDir).count();
        FindingCommand withImg = new FindingCommand(seamCat.id(), 2, DefectSeverity.LOW, "Will fail",
                VALID_PNG, "comp.png", "image/png", null);
        assertThatThrownBy(() -> failingUc.create(qc1, batch.id(), InspectionType.INITIAL, 10, 8, 1, 1, null, List.of(withImg)))
                .isInstanceOf(DomainException.class);
        assertThat(Files.list(tempDir).count()).isEqualTo(filesBefore);

        Inspection draft3 = inspectionUseCase.create(qc1, batch.id(), InspectionType.INITIAL, 10, 10, 0, 0, null, null);
        assertThatThrownBy(() -> failingUc.updateDraft(qc1, draft3.id(), InspectionType.INITIAL, 10, 8, 1, 1, null, List.of(withImg)))
                .isInstanceOf(DomainException.class);
        assertThat(Files.list(tempDir).count()).isEqualTo(filesBefore);
    }

    @Test
    void correctiveActionWorkflowAndGuards() {
        Inspection i1 = inspectionUseCase.create(qc1, batch.id(), InspectionType.FINAL, 100, 80, 10, 10, "ok",
                List.of(new FindingCommand(seamCat.id(), 10, DefectSeverity.HIGH, "Jahitan", null, null, null, null)));
        Inspection i2 = inspectionUseCase.create(qc1, batch.id(), InspectionType.INITIAL, 20, 20, 0, 0, null, null);
        InspectionFinding f1 = inspectionUseCase.getFindings(qc1, i1.id()).get(0);

        // Create validation errors
        assertThatThrownBy(() -> actionUseCase.create(op1, i1.id(), null, "T", "D", null, op1.id(), null)).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> actionUseCase.create(qc1, 9999, null, "T", "D", null, op1.id(), null)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> actionUseCase.create(qc1, i1.id(), 9999, "T", "D", null, op1.id(), null)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> actionUseCase.create(qc1, i2.id(), f1.id(), "T", "D", null, op1.id(), null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> actionUseCase.create(qc1, i1.id(), f1.id(), "T", "D", null, 9999, null)).isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> actionUseCase.create(qc1, i1.id(), f1.id(), "T", "D", null, inactiveUser.id(), null)).isInstanceOf(ValidationException.class);

        CorrectiveAction ca = actionUseCase.create(qc1, i1.id(), f1.id(), "Perbaiki mesin", "Tegangan benang kendor",
                "Kalibrasi mesin jahit", op1.id(), LocalDate.now().plusDays(2));
        assertThat(actionUseCase.listByInspection(qc1, i1.id())).hasSize(1);
        assertThat(actionUseCase.listForUser(op1, null)).hasSize(1);
        assertThat(actionUseCase.listForUser(op1, CorrectiveActionStatus.OPEN)).hasSize(1);
        assertThat(actionUseCase.listForUser(op1, CorrectiveActionStatus.CLOSED)).isEmpty();
        assertThat(actionUseCase.listForUser(qc1, null)).hasSize(1);
        assertThat(actionUseCase.listForUser(qc1, CorrectiveActionStatus.OPEN)).hasSize(1);

        // Operator 2 cannot touch Operator 1's action
        assertThatThrownBy(() -> actionUseCase.startProgress(op2, ca.id())).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> actionUseCase.startProgress(op1, 9999)).isInstanceOf(EntityNotFoundException.class);
        // Cannot skip OPEN -> WAITING_VERIFICATION
        assertThatThrownBy(() -> actionUseCase.submitForVerification(op1, ca.id(), "done")).isInstanceOf(ValidationException.class);

        // Start -> Submit for verification
        actionUseCase.startProgress(op1, ca.id());
        assertThatThrownBy(() -> actionUseCase.submitForVerification(op1, ca.id(), null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> actionUseCase.submitForVerification(op1, ca.id(), "   ")).isInstanceOf(ValidationException.class);
        actionUseCase.submitForVerification(op1, ca.id(), "Mesin sudah dikalibrasi dan diuji 10 sampel");

        // Return for rework requires notes
        assertThatThrownBy(() -> actionUseCase.verify(qc1, ca.id(), false, null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> actionUseCase.verify(qc1, ca.id(), false, " ")).isInstanceOf(ValidationException.class);
        actionUseCase.verify(qc1, ca.id(), false, "Masih ada jahitan loncat pada uji sampel");
        actionUseCase.submitForVerification(qc1, ca.id(), "Ganti jarum dan kalibrasi ulang");

        // Verify approved (both null notes and explicit notes) -> Close -> Reopen -> Reject -> Reopen
        actionUseCase.verify(qc1, ca.id(), true, null);
        actionUseCase.close(qc1, ca.id());
        assertThatThrownBy(() -> actionUseCase.reopen(qc1, ca.id(), null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> actionUseCase.reopen(qc1, ca.id(), " ")).isInstanceOf(ValidationException.class);
        actionUseCase.reopen(qc1, ca.id(), "Muncul gejala berulang");
        assertThatThrownBy(() -> actionUseCase.reject(qc1, ca.id(), null)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> actionUseCase.reject(qc1, ca.id(), " ")).isInstanceOf(ValidationException.class);
        actionUseCase.reject(qc1, ca.id(), "Duplikat tindakan");
        actionUseCase.reopen(admin, ca.id(), "Dibuka kembali oleh admin");

        // Anti self-verification check: QC cannot verify action assigned to themselves, Admin allowed
        CorrectiveAction selfAssigned = actionUseCase.create(admin, i1.id(), null, "Self task", "Desc", null, qc1.id(), null);
        actionUseCase.startProgress(qc1, selfAssigned.id());
        actionUseCase.submitForVerification(qc1, selfAssigned.id(), "Selesai dikerjakan");
        assertThatThrownBy(() -> actionUseCase.verify(qc1, selfAssigned.id(), true, "ok")).isInstanceOf(AuthorizationException.class);
        actionUseCase.verify(admin, selfAssigned.id(), true, "Diverifikasi admin");

        CorrectiveAction adminSelf = actionUseCase.create(admin, i1.id(), null, "Admin task", "Desc", null, admin.id(), null);
        actionUseCase.startProgress(admin, adminSelf.id());
        actionUseCase.submitForVerification(admin, adminSelf.id(), "Selesai");
        actionUseCase.verify(admin, adminSelf.id(), true, "OK");
    }

    @Test
    void analyticsAnomalyDetectionCsvAndAiUseCase() {
        // Empty dashboard (zero denominator)
        DashboardSummary emptySummary = analyticsUseCase.getSummary(op1, null, null, null, null);
        assertThat(emptySummary.qualityMetrics().acceptanceRate()).isEmpty();
        assertThat(emptySummary.anomalyInsight().sufficientData()).isFalse();

        // Create 1 inspection -> insufficient baseline (< 3)
        Inspection i1 = inspectionUseCase.create(qc1, batch.id(), InspectionType.INITIAL, 100, 96, 2, 2, "normal 1",
                List.of(new FindingCommand(seamCat.id(), 2, DefectSeverity.LOW, "Minor", null, null, null, null)));
        DashboardSummary s1 = analyticsUseCase.getSummary(qc1, null, null, product.id(), null);
        assertThat(s1.anomalyInsight().sufficientData()).isFalse();
        assertThat(s1.anomalyInsight().sampleSize()).isEqualTo(1);

        // Add 2 more normal inspections (baseline = 3 inspections, rejection ~ 2%)
        inspectionUseCase.create(qc1, batch.id(), InspectionType.IN_PROCESS, 100, 95, 3, 2, "normal 2", null);
        inspectionUseCase.create(qc1, batch.id(), InspectionType.IN_PROCESS, 100, 96, 2, 2, "normal 3", null);
        DashboardSummary normalSum = analyticsUseCase.getSummary(qc1, null, null, product.id(), null);
        assertThat(normalSum.anomalyInsight().sufficientData()).isTrue();
        assertThat(normalSum.anomalyInsight().anomalyDetected()).isFalse();

        // High rejection inspection -> triggers anomaly (> 5% above baseline)
        Inspection spike = inspectionUseCase.create(qc1, batch.id(), InspectionType.FINAL, 100, 70, 10, 20, "lonjakan cacat",
                List.of(new FindingCommand(seamCat.id(), 18, DefectSeverity.CRITICAL, "Jahitan rusak parah", null, null, null, null)));
        AnomalyInsight spikeInsight = analyticsUseCase.evaluateAnomaly(
                product.id(), new QualityMetrics(100, 70, 10, 20), spike.id());
        assertThat(spikeInsight.sufficientData()).isTrue();
        assertThat(spikeInsight.anomalyDetected()).isTrue();

        // CSV Export
        String csv = analyticsUseCase.exportInspectionsCsv(qc1, new InspectionFilter(null, null, product.id(), null));
        assertThat(csv).startsWith("ID,BatchID,Type,Status,").contains("20.00%");

        // AI Analysis Use Case: success, review approve/reject, failure, not found
        AiService mockAi = mock(AiService.class);
        when(mockAi.isEnabled()).thenReturn(true);
        when(mockAi.getProviderName()).thenReturn("openai-compatible");
        when(mockAi.getModelName()).thenReturn("gpt-4o-mini");
        when(mockAi.getPromptVersion()).thenReturn("defectwise-v1");
        when(mockAi.analyzeInspection(any())).thenReturn(new AiAnalysisResult(
                "Lonjakan cacat jahitan",
                List.of(new SuggestedFinding("SEAM", DefectSeverity.CRITICAL, 0.9, "Banyak jahitan lepas", List.of("Mesin rusak"))),
                List.of(new RecommendedAction("Periksa mesin", "Kalibrasi segera", DefectSeverity.CRITICAL, "Uji 10 unit")),
                List.of("Bukan pemeriksaan fisik"),
                "{\"summary\":\"Lonjakan cacat jahitan\"}",
                "openai-compatible", "gpt-4o-mini", "defectwise-v1"
        ));

        AppConfig appConfig = new AppConfig();
        AiAnalysisUseCase aiUc = appConfig.aiAnalysisUseCase(mockAi, aiRepo, inspectionRepo, findingRepo,
                batchRepo, orderRepo, productRepo, categoryRepo, analyticsUseCase, logRepo);

        assertThat(aiUc.isAiEnabled()).isTrue();
        AiAnalysis generated = aiUc.analyzeInspection(qc1, spike.id());
        assertThat(generated.status()).isEqualTo(AiAnalysisStatus.GENERATED);
        assertThat(aiUc.listAll(qc1)).hasSize(1);
        assertThat(aiUc.listByInspection(admin, spike.id())).hasSize(1);
        assertThatThrownBy(() -> aiUc.analyzeInspection(op1, spike.id())).isInstanceOf(AuthorizationException.class);
        assertThatThrownBy(() -> aiUc.analyzeInspection(qc1, 9999)).isInstanceOf(EntityNotFoundException.class);

        // Approve & Reject reviews
        AiAnalysis approved = aiUc.reviewAnalysis(qc1, generated.id(), true);
        assertThat(approved.status()).isEqualTo(AiAnalysisStatus.APPROVED);
        assertThatThrownBy(() -> aiUc.reviewAnalysis(qc1, generated.id(), false)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> aiUc.reviewAnalysis(qc1, 9999, true)).isInstanceOf(EntityNotFoundException.class);

        AiAnalysis gen2 = aiUc.analyzeInspection(qc1, i1.id());
        AiAnalysis rejected = aiUc.reviewAnalysis(admin, gen2.id(), false);
        assertThat(rejected.status()).isEqualTo(AiAnalysisStatus.REJECTED);

        // AI failure must persist FAILED record and NOT corrupt inspection
        when(mockAi.analyzeInspection(any())).thenThrow(new AiServiceException("AI_TIMEOUT", "Timeout"));
        assertThatThrownBy(() -> aiUc.analyzeInspection(qc1, spike.id())).isInstanceOf(AiServiceException.class);
        assertThat(aiUc.listByInspection(qc1, spike.id())).anyMatch(a -> a.status() == AiAnalysisStatus.FAILED && "AI_TIMEOUT".equals(a.errorCode()));
        assertThat(inspectionRepo.findById(spike.id())).isPresent();

        // Missing batch / order / product edge branches in AiAnalysisUseCase
        ProductionBatchRepository emptyBatchRepo = mock(ProductionBatchRepository.class);
        when(emptyBatchRepo.findById(any())).thenReturn(java.util.Optional.empty());
        AiAnalysisUseCase missingBatchAi = new AiAnalysisUseCase(mockAi, aiRepo, inspectionRepo, findingRepo,
                emptyBatchRepo, orderRepo, productRepo, categoryRepo, analyticsUseCase, logRepo);
        assertThatThrownBy(() -> missingBatchAi.analyzeInspection(qc1, spike.id())).isInstanceOf(EntityNotFoundException.class);

        ProductionOrderRepository emptyOrderRepo = mock(ProductionOrderRepository.class);
        when(emptyOrderRepo.findById(any())).thenReturn(java.util.Optional.empty());
        AiAnalysisUseCase missingOrderAi = new AiAnalysisUseCase(mockAi, aiRepo, inspectionRepo, findingRepo,
                batchRepo, emptyOrderRepo, productRepo, categoryRepo, analyticsUseCase, logRepo);
        assertThatThrownBy(() -> missingOrderAi.analyzeInspection(qc1, spike.id())).isInstanceOf(EntityNotFoundException.class);

        ProductRepository emptyProdRepo = mock(ProductRepository.class);
        when(emptyProdRepo.findById(any())).thenReturn(java.util.Optional.empty());
        AiAnalysisUseCase missingProdAi = new AiAnalysisUseCase(mockAi, aiRepo, inspectionRepo, findingRepo,
                batchRepo, orderRepo, emptyProdRepo, categoryRepo, analyticsUseCase, logRepo);
        assertThatThrownBy(() -> missingProdAi.analyzeInspection(qc1, spike.id())).isInstanceOf(EntityNotFoundException.class);

        // Zero-inspected anomaly edge case
        assertThat(analyticsUseCase.evaluateAnomaly(product.id(), new QualityMetrics(0, 0, 0, 0), null).sufficientData()).isFalse();
    }
}
