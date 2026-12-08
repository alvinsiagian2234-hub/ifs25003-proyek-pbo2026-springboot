package org.delcom.ifs25003springbootdefectwise.usecase.defect;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.DefectCategoryRepository;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDateTime;
import java.util.List;

public class DefectCategoryUseCase {

    private final DefectCategoryRepository categoryRepository;
    private final ActivityLogRepository activityLogRepository;

    public DefectCategoryUseCase(DefectCategoryRepository categoryRepository, ActivityLogRepository activityLogRepository) {
        this.categoryRepository = categoryRepository;
        this.activityLogRepository = activityLogRepository;
    }

    public List<DefectCategory> listAll(User actor) {
        AccessGuard.requireAuthenticated(actor);
        return categoryRepository.findAll();
    }

    public List<DefectCategory> listActive(User actor) {
        AccessGuard.requireAuthenticated(actor);
        return categoryRepository.findAllActive();
    }

    public DefectCategory create(User actor, String code, String name, String description) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        LocalDateTime now = LocalDateTime.now();
        DefectCategory candidate = new DefectCategory(null, code, name, description, true, now, now);
        if (categoryRepository.findByCode(candidate.code()).isPresent()) {
            throw new ValidationException("Kode kategori kecacatan sudah digunakan.");
        }
        if (categoryRepository.findByName(candidate.name()).isPresent()) {
            throw new ValidationException("Nama kategori kecacatan sudah digunakan.");
        }
        DefectCategory saved = categoryRepository.save(candidate);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "DEFECT_CATEGORY", saved.id(),
                "CREATE_DEFECT_CATEGORY", "Menambah kategori " + saved.code(), now));
        return saved;
    }

    public DefectCategory update(User actor, Integer id, String code, String name, String description, boolean active) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        DefectCategory existing = categoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Kategori kecacatan tidak ditemukan."));
        LocalDateTime now = LocalDateTime.now();
        DefectCategory candidate = new DefectCategory(existing.id(), code, name, description, active, existing.createdAt(), now);
        categoryRepository.findByCode(candidate.code())
                .filter(other -> !other.id().equals(id))
                .ifPresent(other -> {
                    throw new ValidationException("Kode kategori sudah digunakan.");
                });
        categoryRepository.findByName(candidate.name())
                .filter(other -> !other.id().equals(id))
                .ifPresent(other -> {
                    throw new ValidationException("Nama kategori sudah digunakan.");
                });
        DefectCategory saved = categoryRepository.save(candidate);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "DEFECT_CATEGORY", saved.id(),
                "UPDATE_DEFECT_CATEGORY", "Memperbarui kategori " + saved.code() + " (aktif=" + active + ")", now));
        return saved;
    }

    public void delete(User actor, Integer id) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        DefectCategory existing = categoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Kategori kecacatan tidak ditemukan."));
        if (categoryRepository.isUsedInFindings(id)) {
            throw new ValidationException("Kategori sudah digunakan pada temuan inspeksi. Nonaktifkan kategori sebagai gantinya.");
        }
        categoryRepository.deleteById(id);
        activityLogRepository.save(new ActivityLog(null, actor.id(), "DEFECT_CATEGORY", id,
                "DELETE_DEFECT_CATEGORY", "Menghapus kategori " + existing.code(), LocalDateTime.now()));
    }
}
