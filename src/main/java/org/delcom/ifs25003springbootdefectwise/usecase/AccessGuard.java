package org.delcom.ifs25003springbootdefectwise.usecase;

import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;
import org.delcom.ifs25003springbootdefectwise.domain.exception.AuthorizationException;

import java.util.Arrays;

public final class AccessGuard {

    private AccessGuard() {
    }

    public static void requireAuthenticated(User actor) {
        if (actor == null || !actor.active()) {
            throw new AuthorizationException("Sesi tidak valid atau akun tidak aktif.");
        }
    }

    public static void requireRole(User actor, UserRole... allowedRoles) {
        requireAuthenticated(actor);
        boolean matched = Arrays.stream(allowedRoles).anyMatch(r -> r == actor.role());
        if (!matched) {
            throw new AuthorizationException("Anda tidak memiliki izin untuk melakukan tindakan ini.");
        }
    }
}
