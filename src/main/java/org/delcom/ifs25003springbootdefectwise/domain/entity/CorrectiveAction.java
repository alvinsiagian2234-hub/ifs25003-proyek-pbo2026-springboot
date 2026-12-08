package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.enums.CorrectiveActionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CorrectiveAction(
        Integer id,
        Integer inspectionId,
        Integer findingId,
        String title,
        String description,
        String actionPlan,
        Integer assignedTo,
        LocalDate dueDate,
        CorrectiveActionStatus status,
        String completionNotes,
        String verificationNotes,
        Integer createdBy,
        Integer verifiedBy,
        LocalDateTime verifiedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public CorrectiveAction {
        if (inspectionId == null) {
            throw new ValidationException("Referensi inspeksi wajib diisi.");
        }
        if (title == null || title.isBlank()) {
            throw new ValidationException("Judul tindakan perbaikan wajib diisi.");
        }
        if (description == null || description.isBlank()) {
            throw new ValidationException("Deskripsi masalah wajib diisi.");
        }
        if (assignedTo == null) {
            throw new ValidationException("Penanggung jawab wajib dipilih.");
        }
        if (status == null) {
            throw new ValidationException("Status tindakan wajib diisi.");
        }
        if (createdBy == null) {
            throw new ValidationException("Pembuat tindakan wajib diisi.");
        }
        title = title.trim();
        description = description.trim();
    }

    public boolean isOverdue(LocalDate today) {
        return dueDate != null
                && dueDate.isBefore(today)
                && status != CorrectiveActionStatus.VERIFIED
                && status != CorrectiveActionStatus.CLOSED
                && status != CorrectiveActionStatus.REJECTED;
    }
}
