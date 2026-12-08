package org.delcom.ifs25003springbootdefectwise.domain.exception;

public class FileStorageException extends DomainException {
    public FileStorageException(String message) {
        super(message);
    }

    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
