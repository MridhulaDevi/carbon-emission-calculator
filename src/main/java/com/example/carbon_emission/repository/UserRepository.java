package com.example.carbon_emission.repository;

import com.example.carbon_emission.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository
        extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByOrganization_IdAndRole(
            Long organizationId, String role);

    Optional<User> findByIdAndOrganization_IdAndRole(
            Long id, Long organizationId, String role);

    boolean existsByOrganization_IdAndEmployeeCode(
            Long organizationId, String employeeCode);

    long countByOrganization_IdAndRoleAndActiveTrue(
            Long organizationId, String role);

    List<User> findByRoleAndActiveTrue(String role);
}