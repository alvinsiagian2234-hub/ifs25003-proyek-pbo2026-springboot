package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.io.Serializable;
import java.time.LocalDateTime;

public record User(
        Integer id,
        String username,
        String passwordHash,
        String fullName,
        UserRole role,
        boolean active,
        String photoPath,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) implements Serializable {
    public User {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new ValidationException("Password hash wajib diisi.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi.");
        }
        if (role == null) {
            throw new ValidationException("Role pengguna wajib ditentukan.");
        }
        username = username.trim();
        fullName = fullName.trim();
    }

    public User withProfile(String newFullName, String newPhotoPath, LocalDateTime now) {
        return new User(id, username, passwordHash, newFullName, role, active, newPhotoPath, createdAt, now);
    }

    public User withPasswordHash(String newPasswordHash, LocalDateTime now) {
        return new User(id, username, newPasswordHash, fullName, role, active, photoPath, createdAt, now);
    }

    public User withRoleAndActive(UserRole newRole, boolean newActive, LocalDateTime now) {
        return new User(id, username, passwordHash, fullName, newRole, newActive, photoPath, createdAt, now);
    }
}
