package org.delcom.ifs25003springbootdefectwise.usecase.auth;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ActivityLog;
import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.AuthorizationException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.EntityNotFoundException;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;
import org.delcom.ifs25003springbootdefectwise.domain.port.FileStorage;
import org.delcom.ifs25003springbootdefectwise.domain.port.PasswordHasher;
import org.delcom.ifs25003springbootdefectwise.domain.repository.ActivityLogRepository;
import org.delcom.ifs25003springbootdefectwise.domain.repository.UserRepository;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.StoredFile;
import org.delcom.ifs25003springbootdefectwise.usecase.AccessGuard;

import java.time.LocalDateTime;

public class AuthUseCase {

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final FileStorage fileStorage;
    private final ActivityLogRepository activityLogRepository;
    private final boolean allowSelfRegistration;

    public AuthUseCase(
            UserRepository userRepository,
            PasswordHasher passwordHasher,
            FileStorage fileStorage,
            ActivityLogRepository activityLogRepository,
            boolean allowSelfRegistration
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.fileStorage = fileStorage;
        this.activityLogRepository = activityLogRepository;
        this.allowSelfRegistration = allowSelfRegistration;
    }

    public boolean isSelfRegistrationAllowed() {
        return allowSelfRegistration;
    }

    public User login(String username, String rawPassword) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Username dan password wajib diisi.");
        }
        User user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new AuthorizationException("Username atau password tidak sesuai."));
        if (!user.active()) {
            throw new AuthorizationException("Akun Anda sedang nonaktif. Hubungi administrator.");
        }
        if (!passwordHasher.matches(rawPassword, user.passwordHash())) {
            throw new AuthorizationException("Username atau password tidak sesuai.");
        }
        activityLogRepository.save(new ActivityLog(null, user.id(), "USER", user.id(), "LOGIN", "Login berhasil", LocalDateTime.now()));
        return user;
    }

    public void logout(User actor) {
        if (actor != null) {
            activityLogRepository.save(new ActivityLog(null, actor.id(), "USER", actor.id(), "LOGOUT", "Logout pengguna", LocalDateTime.now()));
        }
    }

    public User register(String username, String rawPassword, String fullName) {
        if (!allowSelfRegistration) {
            throw new AuthorizationException("Pendaftaran mandiri saat ini dinonaktifkan.");
        }
        validatePasswordStrength(rawPassword);
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (userRepository.findByUsername(username.trim()).isPresent()) {
            throw new ValidationException("Username sudah digunakan.");
        }
        LocalDateTime now = LocalDateTime.now();
        // Self-registration ALWAYS assigns the lowest-privilege role (PRODUCTION_OPERATOR)
        User created = userRepository.save(new User(
                null,
                username.trim(),
                passwordHasher.hash(rawPassword),
                fullName,
                UserRole.PRODUCTION_OPERATOR,
                true,
                null,
                now,
                now
        ));
        activityLogRepository.save(new ActivityLog(null, created.id(), "USER", created.id(), "REGISTER",
                "Registrasi akun baru sebagai PRODUCTION_OPERATOR", now));
        return created;
    }

    public User updateProfile(User actor, String newFullName, byte[] photoBytes, String fileName, String contentType) {
        AccessGuard.requireAuthenticated(actor);
        User current = userRepository.findById(actor.id())
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan."));
        String photoPath = current.photoPath();
        String uploadedPath = null;
        if (photoBytes != null && photoBytes.length > 0) {
            StoredFile stored = fileStorage.storeImage(fileName, contentType, photoBytes);
            uploadedPath = stored.relativePath();
            photoPath = uploadedPath;
        }
        try {
            User updated = userRepository.save(current.withProfile(newFullName, photoPath, LocalDateTime.now()));
            if (uploadedPath != null && current.photoPath() != null) {
                fileStorage.deleteQuietly(current.photoPath());
            }
            activityLogRepository.save(new ActivityLog(null, updated.id(), "USER", updated.id(),
                    "UPDATE_PROFILE", "Pembaruan profil pengguna", LocalDateTime.now()));
            return updated;
        } catch (RuntimeException ex) {
            if (uploadedPath != null) {
                fileStorage.deleteQuietly(uploadedPath);
            }
            throw ex;
        }
    }

    public User changePassword(User actor, String currentPassword, String newPassword) {
        AccessGuard.requireAuthenticated(actor);
        User current = userRepository.findById(actor.id())
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan."));
        if (!passwordHasher.matches(currentPassword, current.passwordHash())) {
            throw new ValidationException("Password saat ini tidak sesuai.");
        }
        validatePasswordStrength(newPassword);
        User updated = userRepository.save(current.withPasswordHash(passwordHasher.hash(newPassword), LocalDateTime.now()));
        activityLogRepository.save(new ActivityLog(null, updated.id(), "USER", updated.id(),
                "CHANGE_PASSWORD", "Password pengguna diperbarui", LocalDateTime.now()));
        return updated;
    }

    public byte[] loadProfilePhoto(User actor) {
        AccessGuard.requireAuthenticated(actor);
        User current = userRepository.findById(actor.id())
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan."));
        if (current.photoPath() == null || current.photoPath().isBlank()) {
            return new byte[0];
        }
        return fileStorage.load(current.photoPath());
    }

    static void validatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password minimal terdiri dari 8 karakter.");
        }
    }
}
