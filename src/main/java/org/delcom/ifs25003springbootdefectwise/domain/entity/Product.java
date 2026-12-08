package org.delcom.ifs25003springbootdefectwise.domain.entity;

import org.delcom.ifs25003springbootdefectwise.domain.exception.ValidationException;

import java.time.LocalDateTime;

public record Product(
        Integer id,
        String sku,
        String name,
        String productType,
        String description,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public Product {
        if (sku == null || sku.isBlank()) {
            throw new ValidationException("SKU produk wajib diisi.");
        }
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama produk wajib diisi.");
        }
        if (productType == null || productType.isBlank()) {
            throw new ValidationException("Jenis produk wajib diisi.");
        }
        sku = sku.trim().toUpperCase();
        name = name.trim();
        productType = productType.trim();
    }
}
