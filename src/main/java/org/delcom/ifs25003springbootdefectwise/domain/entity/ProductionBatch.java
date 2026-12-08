package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionBatchStatus;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDateTime;

public record ProductionBatch(
        Integer id,
        String batchCode,
        Integer productionOrderId,
        int targetQuantity,
        int producedQuantity,
        ProductionBatchStatus status,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public ProductionBatch {
        if (batchCode == null || batchCode.isBlank()) {
            throw new ValidationException("Kode batch wajib diisi.");
        }
        if (productionOrderId == null) {
            throw new ValidationException("Pesanan produksi wajib dipilih.");
        }
        if (targetQuantity <= 0) {
            throw new ValidationException("Kuantitas target batch harus lebih besar dari nol.");
        }
        if (producedQuantity < 0) {
            throw new ValidationException("Kuantitas aktual tidak boleh negatif.");
        }
        if (producedQuantity > targetQuantity) {
            throw new ValidationException("Kuantitas aktual tidak boleh melebihi kuantitas target batch.");
        }
        if (status == null) {
            throw new ValidationException("Status batch wajib diisi.");
        }
        batchCode = batchCode.trim().toUpperCase();
    }
}
