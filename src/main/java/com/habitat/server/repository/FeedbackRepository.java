package com.habitat.server.repository;

import com.habitat.server.model.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    void deleteByUserId(Long userId);
}
