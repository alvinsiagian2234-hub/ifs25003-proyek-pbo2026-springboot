package org.delcom.ifs25003springbootdefectwise.usecase.auth;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.port.PasswordHasher;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.UserRepository;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDateTime;
import java.util.List;

public class UserManagementUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final ActivityLogRepository activityLogRepository;

    public UserManagementUseCase(
            UserRepository userRepository,
            PasswordHasher passwordHasher,
            ActivityLogRepository activityLogRepository
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.activityLogRepository = activityLogRepository;
    }

    public List<User> listAll(User actor) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        return userRepository.findAll();
    }

    public List<User> listActiveOperatorsAndStaff(User actor) {
        AccessGuard.requireAuthenticated(actor);
        return userRepository.findAll().stream().filter(User::active).toList();
    }

    public User createUser(User actor, String username, String rawPassword, String fullName, UserRole role) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        AuthUseCase.validatePasswordStrength(rawPassword);
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (userRepository.findByUsername(username.trim()).isPresent()) {
            throw new ValidationException("Username sudah digunakan.");
        }
        LocalDateTime now = LocalDateTime.now();
        User saved = userRepository.save(new User(
                null, username.trim(), passwordHasher.hash(rawPassword), fullName, role, true, null, now, now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "USER", saved.id(), "CREATE_USER",
                "Membuat pengguna " + saved.username() + " dengan role " + saved.role(), now));
        return saved;
    }

    public User updateUser(User actor, Integer targetUserId, String fullName, UserRole role, boolean active) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        User existing = userRepository.findById(targetUserId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan."));
        if (actor.id().equals(targetUserId) && (!active || role != UserRole.ADMIN)) {
            throw new ValidationException("Administrator tidak dapat menonaktifkan atau menurunkan role akun sendiri.");
        }
        LocalDateTime now = LocalDateTime.now();
        User updated = userRepository.save(new User(
                existing.id(), existing.username(), existing.passwordHash(), fullName, role, active,
                existing.photoPath(), existing.createdAt(), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "USER", updated.id(), "UPDATE_USER",
                "Memperbarui role=" + role + ", aktif=" + active, now));
        return updated;
    }

    public User resetPassword(User actor, Integer targetUserId, String newPassword) {
        AccessGuard.requireRole(actor, UserRole.ADMIN);
        AuthUseCase.validatePasswordStrength(newPassword);
        User existing = userRepository.findById(targetUserId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan."));
        LocalDateTime now = LocalDateTime.now();
        User updated = userRepository.save(existing.withPasswordHash(passwordHasher.hash(newPassword), now));
        activityLogRepository.save(new ActivityLog(null, actor.id(), "USER", updated.id(), "RESET_PASSWORD",
                "Reset password oleh admin", now));
        return updated;
    }
}
