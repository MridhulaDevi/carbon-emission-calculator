package com.example.carbon_emission.repository;

import com.example.carbon_emission.entity.ActivityLog;
import com.example.carbon_emission.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ActivityLogRepository
        extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findByUser(User user);

    void deleteByUser(User user);

    List<ActivityLog>
    findByUser_OrganizationIsNullAndUser_Role(
            String role
    );

    List<ActivityLog>
    findByUser_Organization_IdAndUser_Role(
            Long organizationId,
            String role
    );

    List<ActivityLog>
    findByUser_Organization_IdAndUser_RoleAndLogDateBetween(
            Long organizationId,
            String role,
            LocalDate startDate,
            LocalDate endDate
    );
}