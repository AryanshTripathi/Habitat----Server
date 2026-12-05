package com.habitat.server.service;

import com.habitat.server.exception.IncorrectPasswordException;
import com.habitat.server.model.User;
import com.habitat.server.repository.FeedbackRepository;
import com.habitat.server.repository.HabitRepository;
import com.habitat.server.repository.UserRepository;
import com.habitat.server.repository.UserSettingsRepository;
import com.habitat.server.security.CurrentUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private final UserRepository userRepository;
    private final HabitRepository habitRepository;
    private final UserSettingsRepository settingsRepository;
    private final FeedbackRepository feedbackRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public AccountService(UserRepository userRepository, HabitRepository habitRepository,
                          UserSettingsRepository settingsRepository, FeedbackRepository feedbackRepository,
                          PasswordEncoder passwordEncoder, CurrentUser currentUser) {
        this.userRepository = userRepository;
        this.habitRepository = habitRepository;
        this.settingsRepository = settingsRepository;
        this.feedbackRepository = feedbackRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    /** Permanently removes the signed-in user and everything they own. */
    @Transactional
    public void deleteAccount(String password) {
        Long userId = currentUser.id();
        User user = userRepository.findById(userId).orElseThrow(IncorrectPasswordException::new);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IncorrectPasswordException();
        }
        habitRepository.deleteAll(habitRepository.findByUserId(userId));
        settingsRepository.deleteByUserId(userId);
        feedbackRepository.deleteByUserId(userId);
        userRepository.delete(user);
    }
}
