package com.chubb.apac.claims.user.repository;

import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleAndActiveTrue(Role role);
    List<User> findByRoleAndMarketCodeAndActiveTrue(Role role, String marketCode);
}
