package com.habitat.server.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request and response shape for account preferences. {@code name} may be null = "not chosen yet". */
public record SettingsDto(
    @Size(max = 60) String name,
    @Min(1) @Max(50) int dailyTarget,
    @Size(max = 20) String morningReminder,
    @Size(max = 20) String eveningCheckIn,
    boolean notificationsEnabled,
    boolean soundEffects,
    boolean weeklyReport,
    @Pattern(regexp = "slate|navy|obsidian") String themeVariant
) {
    public static SettingsDto defaults() {
        return new SettingsDto(null, 6, "07:30 AM", "09:00 PM", true, true, true, "slate");
    }
}
