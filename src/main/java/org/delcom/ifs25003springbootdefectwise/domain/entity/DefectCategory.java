package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDateTime;

public record DefectCategory(
        Integer id,
        String code,
        String name,
        String description,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public DefectCategory {
        if (code == null || code.isBlank()) {
            throw new ValidationException("Kode kategori kecacatan wajib diisi.");
        }
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama kategori kecacatan wajib diisi.");
        }
        code = code.trim().toUpperCase();
        name = name.trim();
    }
}
