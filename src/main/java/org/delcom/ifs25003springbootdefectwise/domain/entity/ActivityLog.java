package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDateTime;

public record ActivityLog(
        Integer id,
        Integer userId,
        String entityType,
        Integer entityId,
        String action,
        String details,
        LocalDateTime createdAt
) {
    public ActivityLog {
        if (entityType == null || entityType.isBlank()) {
            throw new ValidationException("Entity type aktivitas wajib diisi.");
        }
        if (action == null || action.isBlank()) {
            throw new ValidationException("Action aktivitas wajib diisi.");
        }
    }
}
