package com.example.carbon_emission.repository;

import com.example.carbon_emission.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrganizationRepository
        extends JpaRepository<Organization, Long> {

    boolean existsByEmailIgnoreCase(String email);

    Optional<Organization> findByEmailIgnoreCase(String email);
}