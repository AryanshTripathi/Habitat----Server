package com.habitat.server.service;

import com.habitat.server.dto.FeedbackRequest;
import com.habitat.server.model.Feedback;
import com.habitat.server.repository.FeedbackRepository;
import com.habitat.server.security.CurrentUser;
import org.springframework.stereotype.Service;

@Service
public class FeedbackService {
    private final FeedbackRepository repository;
    private final CurrentUser currentUser;

    public FeedbackService(FeedbackRepository repository, CurrentUser currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    public void submit(FeedbackRequest request) {
        Feedback feedback = new Feedback();
        feedback.setUserId(currentUser.id());
        feedback.setMessage(request.message().trim());
        repository.save(feedback);
    }
}
