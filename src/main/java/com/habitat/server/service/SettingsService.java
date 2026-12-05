package com.habitat.server.service;

import com.habitat.server.dto.SettingsDto;
import com.habitat.server.model.UserSettings;
import com.habitat.server.repository.UserSettingsRepository;
import com.habitat.server.security.CurrentUser;
import org.springframework.stereotype.Service;

@Service
public class SettingsService {
    private final UserSettingsRepository repository;
    private final CurrentUser currentUser;

    public SettingsService(UserSettingsRepository repository, CurrentUser currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    public SettingsDto get() {
        return repository.findByUserId(currentUser.id()).map(this::toDto).orElseGet(SettingsDto::defaults);
    }

    public SettingsDto save(SettingsDto dto) {
        UserSettings settings = repository.findByUserId(currentUser.id()).orElseGet(() -> {
            UserSettings created = new UserSettings();
            created.setUserId(currentUser.id());
            return created;
        });
        String name = dto.name() == null ? null : dto.name().trim();
        settings.setDisplayName(name == null || name.isEmpty() ? null : name);
        settings.setDailyTarget(dto.dailyTarget());
        settings.setMorningReminder(orDefault(dto.morningReminder(), SettingsDto.defaults().morningReminder()));
        settings.setEveningCheckIn(orDefault(dto.eveningCheckIn(), SettingsDto.defaults().eveningCheckIn()));
        settings.setNotificationsEnabled(dto.notificationsEnabled());
        settings.setSoundEffects(dto.soundEffects());
        settings.setWeeklyReport(dto.weeklyReport());
        settings.setThemeVariant(orDefault(dto.themeVariant(), "slate"));
        return toDto(repository.save(settings));
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private SettingsDto toDto(UserSettings s) {
        return new SettingsDto(s.getDisplayName(), s.getDailyTarget(), s.getMorningReminder(), s.getEveningCheckIn(),
            s.isNotificationsEnabled(), s.isSoundEffects(), s.isWeeklyReport(), s.getThemeVariant());
    }
}
