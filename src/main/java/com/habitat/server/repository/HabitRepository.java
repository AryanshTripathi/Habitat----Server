package com.habitat.server.repository;

import com.habitat.server.model.Habit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {
    List<Habit> findByUserId(Long userId);
    Optional<Habit> findByIdAndUserId(long id, Long userId);
    boolean existsByIdAndUserId(long id, Long userId);
}

