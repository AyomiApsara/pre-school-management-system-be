package com.preschool.management.repository;

import com.preschool.management.entity.User;
import com.preschool.management.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByUsernameOrEmail(String username, String email);
    List<User> findAllByRoleAndActiveTrueOrderByUsernameAsc(Role role);
    Optional<User> findFirstByStudent_IdAndRoleOrderByIdAsc(Long studentId, Role role);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
