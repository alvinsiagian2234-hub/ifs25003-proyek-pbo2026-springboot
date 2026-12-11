package org.delcom.ifs25003springbootdefectwise.usecase.inspection;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.entity.InspectionFinding;
import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionType;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.AuthorizationException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.port.FileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.port.TransactionManager;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.DefectCategoryRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionFindingRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ProductionBatchRepository;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.StoredFile;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class InspectionUseCase {

    public record FindingCommand(
            Integer defectCategoryId,
            int affectedQuantity,
            DefectSeverity severity,
            String description,
            byte[] evidenceBytes,
            String evidenceFileName,
            String evidenceContentType,
            String existingEvidencePath
    ) {
        public FindingCommand {
            evidenceBytes = evidenceBytes == null ? null : evidenceBytes.clone();
        }

        @Override
        public byte[] evidenceBytes() {
            return evidenceBytes == null ? null : evidenceBytes.clone();
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof FindingCommand that)) {
                return false;
            }
            return affectedQuantity == that.affectedQuantity
                    && Objects.equals(defectCategoryId, that.defectCategoryId)
                    && severity == that.severity
                    && Objects.equals(description, that.description)
                    && Arrays.equals(evidenceBytes, that.evidenceBytes)
                    && Objects.equals(evidenceFileName, that.evidenceFileName)
                    && Objects.equals(evidenceContentType, that.evidenceContentType)
                    && Objects.equals(existingEvidencePath, that.existingEvidencePath);
        }

        @Override
        public int hashCode() {
            int result = Objects.hash(defectCategoryId, affectedQuantity, severity, description,
                    evidenceFileName, evidenceContentType, existingEvidencePath);
            return 31 * result + Arrays.hashCode(evidenceBytes);
        }

        @Override
        public String toString() {
            return "FindingCommand[defectCategoryId=" + defectCategoryId
                    + ", affectedQuantity=" + affectedQuantity
                    + ", severity=" + severity
                    + ", description=" + description
                    + ", evidenceBytes=" + (evidenceBytes == null ? "null" : "byte[" + evidenceBytes.length + "]")
                    + ", evidenceFileName=" + evidenceFileName
                    + ", evidenceContentType=" + evidenceContentType
                    + ", existingEvidencePath=" + existingEvidencePath + "]";
        }
    }

    private final InspectionRepository inspectionRepository;
    private final InspectionFindingRepository findingRepository;
    private final ProductionBatchRepository batchRepository;
    private final DefectCategoryRepository categoryRepository;
    private final FileStorage fileStorage;
    private final TransactionManager transactionManager;
    private final ActivityLogRepository activityLogRepository;

    public InspectionUseCase(
            InspectionRepository inspectionRepository,
            InspectionFindingRepository findingRepository,
            ProductionBatchRepository batchRepository,
            DefectCategoryRepository categoryRepository,
            FileStorage fileStorage,
            TransactionManager transactionManager,
            ActivityLogRepository activityLogRepository
    ) {
        this.inspectionRepository = inspectionRepository;
        this.findingRepository = findingRepository;
        this.batchRepository = batchRepository;
        this.categoryRepository = categoryRepository;
        this.fileStorage = fileStorage;
        this.transactionManager = transactionManager;
        this.activityLogRepository = activityLogRepository;
    }

    public List<Inspection> listFiltered(User actor, InspectionFilter filter) {
        AccessGuard.requireAuthenticated(actor);
        return inspectionRepository.findFiltered(filter);
    }

    public Inspection getById(User actor, Integer id) {
        AccessGuard.requireAuthenticated(actor);
        return inspectionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Data inspeksi tidak ditemukan."));
    }

    public List<InspectionFinding> getFindings(User actor, Integer inspectionId) {
        AccessGuard.requireAuthenticated(actor);
        return findingRepository.findByInspectionId(inspectionId);
    }

    public byte[] loadEvidence(User actor, Integer inspectionId, Integer findingId) {
        AccessGuard.requireAuthenticated(actor);
        InspectionFinding finding = findingRepository.findById(findingId)
                .orElseThrow(() -> new EntityNotFoundException("Temuan inspeksi tidak ditemukan."));
        if (!finding.inspectionId().equals(inspectionId) || finding.evidencePath() == null || finding.evidencePath().isBlank()) {
            throw new EntityNotFoundException("Bukti foto temuan tidak ditemukan.");
        }
        return fileStorage.load(finding.evidencePath());
    }

    public Inspection create(
            User actor,
            Integer batchId,
            InspectionType type,
            int inspectedQuantity,
            int acceptedQuantity,
            int reworkQuantity,
            int rejectedQuantity,
            String notes,
            List<FindingCommand> findingCommands
    ) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        ProductionBatch batch = validateInspectableBatch(batchId, inspectedQuantity);
        LocalDateTime now = LocalDateTime.now();
        Inspection candidate = new Inspection(null, batch.id(), actor.id(), type, InspectionStatus.DRAFT,
                inspectedQuantity, acceptedQuantity, reworkQuantity, rejectedQuantity, notes, now, now, now);

        List<String> newlyUploaded = new ArrayList<>();
        try {
            List<InspectionFinding> preparedFindings = prepareFindings(findingCommands, inspectedQuantity, now, newlyUploaded);
            return transactionManager.executeInTransaction(() -> {
                Inspection saved = inspectionRepository.save(candidate);
                for (InspectionFinding f : preparedFindings) {
                    findingRepository.save(f.withInspectionId(saved.id()));
                }
                activityLogRepository.save(new ActivityLog(null, actor.id(), "INSPECTION", saved.id(),
                        "CREATE_INSPECTION", "Membuat inspeksi " + type + " pada batch " + batch.batchCode(), now));
                return saved;
            });
        } catch (RuntimeException ex) {
            newlyUploaded.forEach(fileStorage::deleteQuietly);
            throw ex;
        }
    }

    public Inspection updateDraft(
            User actor,
            Integer inspectionId,
            InspectionType type,
            int inspectedQuantity,
            int acceptedQuantity,
            int reworkQuantity,
            int rejectedQuantity,
            String notes,
            List<FindingCommand> findingCommands
    ) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        Inspection existing = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new EntityNotFoundException("Data inspeksi tidak ditemukan."));
        if (!existing.inspectionStatus().isEditable()) {
            throw new ValidationException("Inspeksi yang sudah disubmit atau direview tidak dapat diubah.");
        }
        if (actor.role() != UserRole.ADMIN && !existing.inspectorId().equals(actor.id())) {
            throw new AuthorizationException("Anda tidak memiliki izin untuk mengubah inspeksi petugas lain.");
        }
        validateInspectableBatch(existing.batchId(), inspectedQuantity);

        LocalDateTime now = LocalDateTime.now();
        Inspection candidate = new Inspection(existing.id(), existing.batchId(), existing.inspectorId(), type,
                existing.inspectionStatus(), inspectedQuantity, acceptedQuantity, reworkQuantity, rejectedQuantity,
                notes, existing.inspectedAt(), existing.createdAt(), now);

        List<String> newlyUploaded = new ArrayList<>();
        try {
            List<InspectionFinding> preparedFindings = prepareFindings(findingCommands, inspectedQuantity, now, newlyUploaded);
            return transactionManager.executeInTransaction(() -> {
                Inspection saved = inspectionRepository.save(candidate);
                findingRepository.deleteByInspectionId(saved.id());
                for (InspectionFinding f : preparedFindings) {
                    findingRepository.save(f.withInspectionId(saved.id()));
                }
                activityLogRepository.save(new ActivityLog(null, actor.id(), "INSPECTION", saved.id(),
                        "UPDATE_INSPECTION", "Memperbarui draft inspeksi #" + saved.id(), now));
                return saved;
            });
        } catch (RuntimeException ex) {
            newlyUploaded.forEach(fileStorage::deleteQuietly);
            throw ex;
        }
    }

    public Inspection submit(User actor, Integer inspectionId) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        Inspection existing = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new EntityNotFoundException("Data inspeksi tidak ditemukan."));
        if (existing.inspectionStatus() != InspectionStatus.DRAFT) {
            throw new ValidationException("Hanya inspeksi berstatus DRAFT yang dapat disubmit.");
        }
        if (actor.role() != UserRole.ADMIN && !existing.inspectorId().equals(actor.id())) {
            throw new AuthorizationException("Anda tidak memiliki izin untuk mensubmit inspeksi petugas lain.");
        }
        LocalDateTime now = LocalDateTime.now();
        Inspection saved = inspectionRepository.save(new Inspection(
                existing.id(), existing.batchId(), existing.inspectorId(), existing.inspectionType(),
                InspectionStatus.SUBMITTED, existing.inspectedQuantity(), existing.acceptedQuantity(),
                existing.reworkQuantity(), existing.rejectedQuantity(), existing.notes(),
                existing.inspectedAt(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "INSPECTION", saved.id(),
                "SUBMIT_INSPECTION", "Submit inspeksi #" + saved.id(), now));
        return saved;
    }

    public Inspection review(User actor, Integer inspectionId) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        Inspection existing = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new EntityNotFoundException("Data inspeksi tidak ditemukan."));
        if (existing.inspectionStatus() != InspectionStatus.SUBMITTED) {
            throw new ValidationException("Hanya inspeksi berstatus SUBMITTED yang dapat direview.");
        }
        LocalDateTime now = LocalDateTime.now();
        Inspection saved = inspectionRepository.save(new Inspection(
                existing.id(), existing.batchId(), existing.inspectorId(), existing.inspectionType(),
                InspectionStatus.REVIEWED, existing.inspectedQuantity(), existing.acceptedQuantity(),
                existing.reworkQuantity(), existing.rejectedQuantity(), existing.notes(),
                existing.inspectedAt(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "INSPECTION", saved.id(),
                "REVIEW_INSPECTION", "Review final inspeksi #" + saved.id(), now));
        return saved;
    }

    private ProductionBatch validateInspectableBatch(Integer batchId, int inspectedQuantity) {
        ProductionBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new EntityNotFoundException("Batch produksi tidak ditemukan."));
        if (!batch.status().isInspectable()) {
            throw new ValidationException("Batch tidak dapat diperiksa pada status saat ini.");
        }
        if (batch.producedQuantity() <= 0 || inspectedQuantity > batch.producedQuantity()) {
            throw new ValidationException("Jumlah diperiksa melebihi jumlah produksi aktual yang tersedia pada batch.");
        }
        return batch;
    }

    private List<InspectionFinding> prepareFindings(
            List<FindingCommand> commands,
            int inspectedQuantity,
            LocalDateTime now,
            List<String> newlyUploaded
    ) {
        List<InspectionFinding> prepared = new ArrayList<>();
        if (commands == null) {
            return prepared;
        }
        for (FindingCommand cmd : commands) {
            DefectCategory cat = categoryRepository.findById(cmd.defectCategoryId())
                    .orElseThrow(() -> new EntityNotFoundException("Kategori kecacatan tidak ditemukan."));
            if (!cat.active()) {
                throw new ValidationException("Kategori kecacatan nonaktif tidak dapat digunakan pada inspeksi baru.");
            }
            if (cmd.affectedQuantity() > inspectedQuantity) {
                throw new ValidationException("Jumlah unit terdampak tidak boleh melebihi jumlah unit diperiksa.");
            }
            String evidencePath = cmd.existingEvidencePath();
            byte[] evidenceBytes = cmd.evidenceBytes();
            if (evidenceBytes != null && evidenceBytes.length > 0) {
                StoredFile stored = fileStorage.storeImage(cmd.evidenceFileName(), cmd.evidenceContentType(), evidenceBytes);
                evidencePath = stored.relativePath();
                newlyUploaded.add(evidencePath);
            }
            prepared.add(new InspectionFinding(null, null, cat.id(), cmd.affectedQuantity(),
                    cmd.severity(), cmd.description(), evidencePath, now));
        }
        return prepared;
    }
}
