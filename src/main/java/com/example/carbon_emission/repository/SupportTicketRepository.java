package com.example.carbon_emission.repository;

import com.example.carbon_emission.entity.SupportTicket;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface SupportTicketRepository
        extends JpaRepository<SupportTicket, Long> {

    @Query("""
        SELECT t FROM SupportTicket t
        JOIN FETCH t.user u
        WHERE LOWER(u.email) = LOWER(:email)
        ORDER BY t.createdAt DESC
    """)
    List<SupportTicket> findByUserEmailOrderByCreatedAtDesc(
            @Param("email") String email
    );

    @EntityGraph(attributePaths = "user")
    List<SupportTicket> findAllByOrderByCreatedAtDesc();

    @Query("""
        SELECT t FROM SupportTicket t
        JOIN FETCH t.user u
        WHERE t.id = :id
        AND LOWER(u.email) = LOWER(:email)
    """)
    Optional<SupportTicket> findByIdAndUserEmail(
            @Param("id") Long id,
            @Param("email") String email
    );

    @Override
    @EntityGraph(attributePaths = "user")
    Optional<SupportTicket> findById(Long id);
}