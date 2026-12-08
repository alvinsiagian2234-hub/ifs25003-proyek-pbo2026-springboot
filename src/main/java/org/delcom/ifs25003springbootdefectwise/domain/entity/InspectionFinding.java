package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.enums.DefectSeverity;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDateTime;

public record InspectionFinding(
        Integer id,
        Integer inspectionId,
        Integer defectCategoryId,
        int affectedQuantity,
        DefectSeverity severity,
        String description,
        String evidencePath,
        LocalDateTime createdAt
) {
    public InspectionFinding {
        if (defectCategoryId == null) {
            throw new ValidationException("Kategori kecacatan wajib dipilih.");
        }
        if (affectedQuantity <= 0) {
            throw new ValidationException("Jumlah unit terdampak harus lebih besar dari nol.");
        }
        if (severity == null) {
            throw new ValidationException("Tingkat keparahan wajib dipilih.");
        }
        if (description == null || description.isBlank()) {
            throw new ValidationException("Deskripsi temuan wajib diisi.");
        }
        description = description.trim();
    }

    public InspectionFinding withInspectionId(Integer newInspectionId) {
        return new InspectionFinding(id, newInspectionId, defectCategoryId, affectedQuantity, severity, description, evidencePath, createdAt);
    }
}
