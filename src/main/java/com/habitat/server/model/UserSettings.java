package com.habitat.server.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

/** Per-account preferences, so they follow the user across devices. One row per user, created on first save. */
@Entity
public class UserSettings {
    @Id
    @GeneratedValue
    private Long id;

    @Column(nullable = false, unique = true)
    private Long userId;

    private String displayName;
    private int dailyTarget;
    private String morningReminder;
    private String eveningCheckIn;
    private boolean notificationsEnabled;
    private boolean soundEffects;
    private boolean weeklyReport;
    private String themeVariant;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public int getDailyTarget() { return dailyTarget; }
    public void setDailyTarget(int dailyTarget) { this.dailyTarget = dailyTarget; }
    public String getMorningReminder() { return morningReminder; }
    public void setMorningReminder(String morningReminder) { this.morningReminder = morningReminder; }
    public String getEveningCheckIn() { return eveningCheckIn; }
    public void setEveningCheckIn(String eveningCheckIn) { this.eveningCheckIn = eveningCheckIn; }
    public boolean isNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(boolean v) { this.notificationsEnabled = v; }
    public boolean isSoundEffects() { return soundEffects; }
    public void setSoundEffects(boolean v) { this.soundEffects = v; }
    public boolean isWeeklyReport() { return weeklyReport; }
    public void setWeeklyReport(boolean v) { this.weeklyReport = v; }
    public String getThemeVariant() { return themeVariant; }
    public void setThemeVariant(String themeVariant) { this.themeVariant = themeVariant; }
}
