package org.delcom.ifs25003springbootdefectwise.usecase.ai;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.AiAnalysis;
import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.entity.InspectionFinding;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.AiAnalysisStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.AiServiceException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.port.AiService;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.AiAnalysisRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.DefectCategoryRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionFindingRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionBatchRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionOrderRepository;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiAnalysisResult;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AiInspectionInput;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.AnomalyInsight;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.QualityMetrics;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;
import org.delcom.ifs25003springbootdefectwise.usecase.analytics.DashboardAnalyticsUseCase;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AiAnalysisUseCase {

    private final AiService aiService;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final InspectionRepository inspectionRepository;
    private final InspectionFindingRepository findingRepository;
    private final ProductionBatchRepository batchRepository;
    private final ProductionOrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final DefectCategoryRepository categoryRepository;
    private final DashboardAnalyticsUseCase analyticsUseCase;
    private final ActivityLogRepository activityLogRepository;

    public AiAnalysisUseCase(
            AiService aiService,
            AiAnalysisRepository aiAnalysisRepository,
            InspectionRepository inspectionRepository,
            InspectionFindingRepository findingRepository,
            ProductionBatchRepository batchRepository,
            ProductionOrderRepository orderRepository,
            ProductRepository productRepository,
            DefectCategoryRepository categoryRepository,
            DashboardAnalyticsUseCase analyticsUseCase,
            ActivityLogRepository activityLogRepository
    ) {
        this.aiService = aiService;
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.inspectionRepository = inspectionRepository;
        this.findingRepository = findingRepository;
        this.batchRepository = batchRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.analyticsUseCase = analyticsUseCase;
        this.activityLogRepository = activityLogRepository;
    }

    public boolean isAiEnabled() {
        return aiService.isEnabled();
    }

    public List<AiAnalysis> listAll(User actor) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        return aiAnalysisRepository.findAll();
    }

    public List<AiAnalysis> listByInspection(User actor, Integer inspectionId) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        return aiAnalysisRepository.findByInspectionId(inspectionId);
    }

    public AiAnalysis analyzeInspection(User actor, Integer inspectionId) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        Inspection inspection = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new EntityNotFoundException("Data inspeksi tidak ditemukan."));
        ProductionBatch batch = batchRepository.findById(inspection.batchId())
                .orElseThrow(() -> new EntityNotFoundException("Batch produksi tidak ditemukan."));
        ProductionOrder order = orderRepository.findById(batch.productionOrderId())
                .orElseThrow(() -> new EntityNotFoundException("Pesanan produksi tidak ditemukan."));
        Product product = productRepository.findById(order.productId())
                .orElseThrow(() -> new EntityNotFoundException("Produk tidak ditemukan."));

        List<DefectCategory> allCategories = categoryRepository.findAll();
        Map<Integer, String> catCodeById = allCategories.stream()
                .collect(Collectors.toMap(DefectCategory::id, DefectCategory::code));
        List<String> allowedActiveCodes = allCategories.stream()
                .filter(DefectCategory::active)
                .map(DefectCategory::code)
                .toList();

        List<InspectionFinding> findings = findingRepository.findByInspectionId(inspectionId);
        List<String> findingSummaries = findings.stream()
                .map(f -> catCodeById.getOrDefault(f.defectCategoryId(), "OTHER")
                        + " (" + f.severity() + ", " + f.affectedQuantity() + " unit): " + f.description())
                .toList();

        QualityMetrics currentMetrics = new QualityMetrics(
                inspection.inspectedQuantity(), inspection.acceptedQuantity(),
                inspection.reworkQuantity(), inspection.rejectedQuantity());
        AnomalyInsight insight = analyticsUseCase.evaluateAnomaly(product.id(), currentMetrics, inspection.id());

        AiInspectionInput input = new AiInspectionInput(
                product.sku(),
                product.name(),
                product.productType(),
                batch.batchCode(),
                inspection.inspectionType(),
                inspection.inspectedQuantity(),
                inspection.acceptedQuantity(),
                inspection.reworkQuantity(),
                inspection.rejectedQuantity(),
                inspection.notes(),
                allowedActiveCodes,
                findingSummaries,
                insight.message()
        );

        LocalDateTime now = LocalDateTime.now();
        try {
            AiAnalysisResult result = aiService.analyzeInspection(input);
            AiAnalysis saved = aiAnalysisRepository.save(new AiAnalysis(
                    null, inspection.id(), actor.id(), null,
                    result.provider(), result.model(), result.promptVersion(),
                    result.rawValidatedJson(), AiAnalysisStatus.GENERATED, null, now, null));
            activityLogRepository.save(new ActivityLog(null, actor.id(), "AI_ANALYSIS", saved.id(),
                    "REQUEST_AI_ANALYSIS", "Analisis AI selesai untuk inspeksi #" + inspection.id(), now));
            return saved;
        } catch (AiServiceException ex) {
            AiAnalysis failed = aiAnalysisRepository.save(new AiAnalysis(
                    null, inspection.id(), actor.id(), null,
                    aiService.getProviderName(), aiService.getModelName(), aiService.getPromptVersion(),
                    null, AiAnalysisStatus.FAILED, ex.getErrorCode(), now, null));
            activityLogRepository.save(new ActivityLog(null, actor.id(), "AI_ANALYSIS", failed.id(),
                    "AI_ANALYSIS_FAILED", "Gagal analisis AI (" + ex.getErrorCode() + ")", now));
            throw ex;
        }
    }

    public AiAnalysis reviewAnalysis(User actor, Integer analysisId, boolean approve) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        AiAnalysis existing = aiAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new EntityNotFoundException("Riwayat analisis AI tidak ditemukan."));
        if (existing.status() != AiAnalysisStatus.GENERATED) {
            throw new ValidationException("Hanya hasil analisis berstatus GENERATED yang dapat ditinjau.");
        }
        AiAnalysisStatus next = approve ? AiAnalysisStatus.APPROVED : AiAnalysisStatus.REJECTED;
        LocalDateTime now = LocalDateTime.now();
        AiAnalysis updated = aiAnalysisRepository.save(new AiAnalysis(
                existing.id(), existing.inspectionId(), existing.requestedBy(), actor.id(),
                existing.provider(), existing.model(), existing.promptVersion(),
                existing.resultJson(), next, existing.errorCode(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "AI_ANALYSIS", updated.id(),
                "REVIEW_AI_ANALYSIS", "Hasil AI ditandai " + next, now));
        return updated;
    }
}
