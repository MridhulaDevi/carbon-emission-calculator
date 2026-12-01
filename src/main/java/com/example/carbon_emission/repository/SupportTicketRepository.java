package com.example.carbon_emission.repository;

import com.example.carbon_emission.entity.SupportTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository
        extends JpaRepository<SupportTicket, Long> {

    @EntityGraph(attributePaths = "user")
    List<SupportTicket> findByUserEmailOrderByCreatedAtDesc(
            String email
    );

    @EntityGraph(attributePaths = "user")
    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "user")
    Optional<SupportTicket> findByIdAndUserEmail(
            Long id, String email
    );

    @Override
    @EntityGraph(attributePaths = "user")
    Optional<SupportTicket> findById(Long id);
}