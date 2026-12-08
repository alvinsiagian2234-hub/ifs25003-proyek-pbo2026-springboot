package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionStatus;
import org.delcom.ifs25003springbootdefectwise.domain.enums.InspectionType;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDateTime;

public record Inspection(
        Integer id,
        Integer batchId,
        Integer inspectorId,
        InspectionType inspectionType,
        InspectionStatus inspectionStatus,
        int inspectedQuantity,
        int acceptedQuantity,
        int reworkQuantity,
        int rejectedQuantity,
        String notes,
        LocalDateTime inspectedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public Inspection {
        if (batchId == null) {
            throw new ValidationException("Batch produksi wajib dipilih.");
        }
        if (inspectorId == null) {
            throw new ValidationException("Petugas QC wajib ditentukan.");
        }
        if (inspectionType == null) {
            throw new ValidationException("Tipe inspeksi wajib dipilih.");
        }
        if (inspectionStatus == null) {
            throw new ValidationException("Status inspeksi wajib ditentukan.");
        }
        if (inspectedQuantity <= 0) {
            throw new ValidationException("Jumlah unit diperiksa harus lebih besar dari nol.");
        }
        if (acceptedQuantity < 0 || reworkQuantity < 0 || rejectedQuantity < 0) {
            throw new ValidationException("Jumlah diterima, rework, dan ditolak tidak boleh negatif.");
        }
        if (acceptedQuantity + reworkQuantity + rejectedQuantity != inspectedQuantity) {
            throw new ValidationException("Total diterima, rework, dan ditolak harus sama dengan jumlah diperiksa.");
        }
    }
}
