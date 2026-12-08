package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.enums.ProductionOrderStatus;
import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProductionOrder(
        Integer id,
        String orderNumber,
        Integer productId,
        String customerReference,
        int plannedQuantity,
        LocalDate dueDate,
        ProductionOrderStatus status,
        String notes,
        Integer createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public ProductionOrder {
        if (orderNumber == null || orderNumber.isBlank()) {
            throw new ValidationException("Nomor pesanan wajib diisi.");
        }
        if (productId == null) {
            throw new ValidationException("Produk wajib dipilih.");
        }
        if (plannedQuantity <= 0) {
            throw new ValidationException("Kuantitas rencana harus lebih besar dari nol.");
        }
        if (status == null) {
            throw new ValidationException("Status pesanan wajib diisi.");
        }
        if (createdBy == null) {
            throw new ValidationException("Pembuat pesanan wajib diisi.");
        }
        orderNumber = orderNumber.trim().toUpperCase();
    }
}
