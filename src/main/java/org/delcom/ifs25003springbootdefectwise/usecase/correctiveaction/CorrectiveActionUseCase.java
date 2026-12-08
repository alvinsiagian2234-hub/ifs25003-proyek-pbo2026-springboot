package org.delcom.ifs25003springbootdefectwise.usecase.correctiveaction;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.CorrectiveAction;
import org.delcom.ifs25003springbootdefectwise.domain.entity.InspectionFinding;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.CorrectiveActionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.AuthorizationException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.CorrectiveActionRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionFindingRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.InspectionRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.UserRepository;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class CorrectiveActionUseCase {

    private final CorrectiveActionRepository actionRepository;
    private final InspectionRepository inspectionRepository;
    private final InspectionFindingRepository findingRepository;
    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;

    public CorrectiveActionUseCase(
            CorrectiveActionRepository actionRepository,
            InspectionRepository inspectionRepository,
            InspectionFindingRepository findingRepository,
            UserRepository userRepository,
            ActivityLogRepository activityLogRepository
    ) {
        this.actionRepository = actionRepository;
        this.inspectionRepository = inspectionRepository;
        this.findingRepository = findingRepository;
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
    }

    public List<CorrectiveAction> listForUser(User actor, CorrectiveActionStatus statusFilter) {
        AccessGuard.requireAuthenticated(actor);
        List<CorrectiveAction> list = actor.role() == UserRole.PRODUCTION_OPERATOR
                ? actionRepository.findByAssignedTo(actor.id())
                : (statusFilter != null ? actionRepository.findByStatus(statusFilter) : actionRepository.findAll());
        if (actor.role() == UserRole.PRODUCTION_OPERATOR && statusFilter != null) {
            return list.stream().filter(a -> a.status() == statusFilter).toList();
        }
        return list;
    }

    public List<CorrectiveAction> listByInspection(User actor, Integer inspectionId) {
        AccessGuard.requireAuthenticated(actor);
        return actionRepository.findByInspectionId(inspectionId);
    }

    public CorrectiveAction create(
            User actor,
            Integer inspectionId,
            Integer findingId,
            String title,
            String description,
            String actionPlan,
            Integer assignedTo,
            LocalDate dueDate
    ) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new EntityNotFoundException("Data inspeksi tidak ditemukan."));
        if (findingId != null) {
            InspectionFinding finding = findingRepository.findById(findingId)
                    .orElseThrow(() -> new EntityNotFoundException("Temuan inspeksi tidak ditemukan."));
            if (!finding.inspectionId().equals(inspectionId)) {
                throw new ValidationException("Temuan tidak terkait dengan inspeksi yang dipilih.");
            }
        }
        User assignee = userRepository.findById(assignedTo)
                .orElseThrow(() -> new EntityNotFoundException("Penanggung jawab tidak ditemukan."));
        if (!assignee.active()) {
            throw new ValidationException("Penanggung jawab yang dipilih sedang nonaktif.");
        }
        LocalDateTime now = LocalDateTime.now();
        CorrectiveAction saved = actionRepository.save(new CorrectiveAction(
                null, inspectionId, findingId, title, description, actionPlan, assignedTo, dueDate,
                CorrectiveActionStatus.OPEN, null, null, actor.id(), null, null, now, now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "CORRECTIVE_ACTION", saved.id(),
                "CREATE_ACTION", "Menugaskan tindakan perbaikan ke user #" + assignedTo, now));
        return saved;
    }

    public CorrectiveAction startProgress(User actor, Integer actionId) {
        AccessGuard.requireAuthenticated(actor);
        CorrectiveAction existing = getExisting(actionId);
        enforceAssigneeOrStaff(actor, existing);
        requireTransition(existing, CorrectiveActionStatus.IN_PROGRESS);
        LocalDateTime now = LocalDateTime.now();
        CorrectiveAction saved = actionRepository.save(new CorrectiveAction(
                existing.id(), existing.inspectionId(), existing.findingId(), existing.title(), existing.description(),
                existing.actionPlan(), existing.assignedTo(), existing.dueDate(), CorrectiveActionStatus.IN_PROGRESS,
                existing.completionNotes(), existing.verificationNotes(), existing.createdBy(),
                existing.verifiedBy(), existing.verifiedAt(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "CORRECTIVE_ACTION", saved.id(),
                "START_ACTION", "Memulai pelaksanaan tindakan perbaikan", now));
        return saved;
    }

    public CorrectiveAction submitForVerification(User actor, Integer actionId, String completionNotes) {
        AccessGuard.requireAuthenticated(actor);
        CorrectiveAction existing = getExisting(actionId);
        enforceAssigneeOrStaff(actor, existing);
        requireTransition(existing, CorrectiveActionStatus.WAITING_VERIFICATION);
        if (completionNotes == null || completionNotes.isBlank()) {
            throw new ValidationException("Catatan penyelesaian wajib diisi sebelum mengajukan verifikasi.");
        }
        LocalDateTime now = LocalDateTime.now();
        CorrectiveAction saved = actionRepository.save(new CorrectiveAction(
                existing.id(), existing.inspectionId(), existing.findingId(), existing.title(), existing.description(),
                existing.actionPlan(), existing.assignedTo(), existing.dueDate(), CorrectiveActionStatus.WAITING_VERIFICATION,
                completionNotes.trim(), existing.verificationNotes(), existing.createdBy(),
                existing.verifiedBy(), existing.verifiedAt(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "CORRECTIVE_ACTION", saved.id(),
                "SUBMIT_VERIFICATION", "Mengajukan verifikasi tindakan perbaikan", now));
        return saved;
    }

    public CorrectiveAction verify(User actor, Integer actionId, boolean approved, String verificationNotes) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        CorrectiveAction existing = getExisting(actionId);
        if (actor.id().equals(existing.assignedTo()) && actor.role() != UserRole.ADMIN) {
            throw new AuthorizationException("Petugas yang mengerjakan tindakan tidak dapat memverifikasi tindakannya sendiri.");
        }
        CorrectiveActionStatus target = approved ? CorrectiveActionStatus.VERIFIED : CorrectiveActionStatus.IN_PROGRESS;
        requireTransition(existing, target);
        if (!approved && (verificationNotes == null || verificationNotes.isBlank())) {
            throw new ValidationException("Catatan verifikasi wajib diisi saat mengembalikan tindakan untuk perbaikan ulang.");
        }
        LocalDateTime now = LocalDateTime.now();
        String notes = verificationNotes == null ? existing.verificationNotes() : verificationNotes.trim();
        CorrectiveAction saved = actionRepository.save(new CorrectiveAction(
                existing.id(), existing.inspectionId(), existing.findingId(), existing.title(), existing.description(),
                existing.actionPlan(), existing.assignedTo(), existing.dueDate(), target,
                existing.completionNotes(), notes, existing.createdBy(),
                approved ? actor.id() : null, approved ? now : null, existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "CORRECTIVE_ACTION", saved.id(),
                approved ? "VERIFY_ACTION" : "RETURN_ACTION", "Status tindakan menjadi " + target, now));
        return saved;
    }

    public CorrectiveAction close(User actor, Integer actionId) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        CorrectiveAction existing = getExisting(actionId);
        requireTransition(existing, CorrectiveActionStatus.CLOSED);
        LocalDateTime now = LocalDateTime.now();
        CorrectiveAction saved = actionRepository.save(new CorrectiveAction(
                existing.id(), existing.inspectionId(), existing.findingId(), existing.title(), existing.description(),
                existing.actionPlan(), existing.assignedTo(), existing.dueDate(), CorrectiveActionStatus.CLOSED,
                existing.completionNotes(), existing.verificationNotes(), existing.createdBy(),
                existing.verifiedBy(), existing.verifiedAt(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "CORRECTIVE_ACTION", saved.id(),
                "CLOSE_ACTION", "Menutup tindakan perbaikan #" + saved.id(), now));
        return saved;
    }

    public CorrectiveAction reject(User actor, Integer actionId, String reason) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        CorrectiveAction existing = getExisting(actionId);
        requireTransition(existing, CorrectiveActionStatus.REJECTED);
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("Alasan penolakan tindakan wajib diisi.");
        }
        LocalDateTime now = LocalDateTime.now();
        CorrectiveAction saved = actionRepository.save(new CorrectiveAction(
                existing.id(), existing.inspectionId(), existing.findingId(), existing.title(), existing.description(),
                existing.actionPlan(), existing.assignedTo(), existing.dueDate(), CorrectiveActionStatus.REJECTED,
                existing.completionNotes(), reason.trim(), existing.createdBy(),
                actor.id(), now, existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "CORRECTIVE_ACTION", saved.id(),
                "REJECT_ACTION", "Menolak tindakan perbaikan #" + saved.id(), now));
        return saved;
    }

    public CorrectiveAction reopen(User actor, Integer actionId, String reason) {
        AccessGuard.requireRole(actor, UserRole.ADMIN, UserRole.QC_INSPECTOR);
        CorrectiveAction existing = getExisting(actionId);
        requireTransition(existing, CorrectiveActionStatus.OPEN);
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("Alasan pembukaan ulang tindakan wajib diisi.");
        }
        LocalDateTime now = LocalDateTime.now();
        CorrectiveAction saved = actionRepository.save(new CorrectiveAction(
                existing.id(), existing.inspectionId(), existing.findingId(), existing.title(), existing.description(),
                existing.actionPlan(), existing.assignedTo(), existing.dueDate(), CorrectiveActionStatus.OPEN,
                existing.completionNotes(), reason.trim(), existing.createdBy(),
                null, null, existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "CORRECTIVE_ACTION", saved.id(),
                "REOPEN_ACTION", "Membuka ulang tindakan perbaikan #" + saved.id(), now));
        return saved;
    }

    private CorrectiveAction getExisting(Integer actionId) {
        return actionRepository.findById(actionId)
                .orElseThrow(() -> new EntityNotFoundException("Tindakan perbaikan tidak ditemukan."));
    }

    private void enforceAssigneeOrStaff(User actor, CorrectiveAction action) {
        if (actor.role() == UserRole.PRODUCTION_OPERATOR && !action.assignedTo().equals(actor.id())) {
            throw new AuthorizationException("Operator hanya dapat memperbarui tindakan perbaikan yang ditugaskan kepadanya.");
        }
    }

    private void requireTransition(CorrectiveAction existing, CorrectiveActionStatus target) {
        if (!existing.status().canTransitionTo(target)) {
            throw new ValidationException("Perubahan status tindakan dari " + existing.status() + " ke " + target + " tidak diizinkan.");
        }
    }
}
