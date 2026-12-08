package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.enums.AiAnalysisStatus;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDateTime;

public record AiAnalysis(
        Integer id,
        Integer inspectionId,
        Integer requestedBy,
        Integer reviewedBy,
        String provider,
        String model,
        String promptVersion,
        String resultJson,
        AiAnalysisStatus status,
        String errorCode,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt
) {
    public AiAnalysis {
        if (inspectionId == null) {
            throw new ValidationException("ID inspeksi wajib diisi.");
        }
        if (requestedBy == null) {
            throw new ValidationException("Peminta analisis AI wajib diisi.");
        }
        if (provider == null || provider.isBlank()) {
            throw new ValidationException("Provider AI wajib diisi.");
        }
        if (model == null || model.isBlank()) {
            throw new ValidationException("Model AI wajib diisi.");
        }
        if (promptVersion == null || promptVersion.isBlank()) {
            throw new ValidationException("Versi prompt wajib diisi.");
        }
        if (status == null) {
            throw new ValidationException("Status analisis AI wajib diisi.");
        }
    }
}
