package org.delcom.ifs25003springbootdefectwise.domain.port;

public interface PasswordHasher {
    String hash(String rawPassword);

    boolean matches(String rawPassword, String encodedHash);
}
