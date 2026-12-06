package com.example.carbon_emission.repository;

import com.example.carbon_emission.entity.Goal;
import com.example.carbon_emission.entity.User;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;

public interface GoalRepository
        extends JpaRepository<Goal, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Goal> findByUser(User user);
}