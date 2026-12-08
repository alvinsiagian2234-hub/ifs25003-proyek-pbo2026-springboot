package org.delcom.ifs25003springbootdefectwise.domain.port;

import org.delcom.ifs25003springbootdefectwise.domain.valueobject.StoredFile;

public interface FileStorage {
    StoredFile storeImage(String originalFileName, String contentType, byte[] data);

    byte[] load(String relativePath);

    void deleteQuietly(String relativePath);
}
