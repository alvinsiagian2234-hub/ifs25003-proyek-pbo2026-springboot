package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.User;
import org.delcom.ifs25003springbootdefectwise.domain.enums.UserRole;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends IRepository<User, Integer> {
    Optional<User> findByUsername(String username);

    List<User> findByRole(UserRole role);
}
