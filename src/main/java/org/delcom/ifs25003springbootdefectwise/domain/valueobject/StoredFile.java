package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

public record StoredFile(
        String relativePath,
        String contentType,
        long sizeBytes
) {
}
