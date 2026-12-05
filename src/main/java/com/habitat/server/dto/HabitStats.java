package com.habitat.server.dto;

/**
 * All-time numbers for one habit, measured over every scheduled day since it was created (today only counts
 * once it is done, because it can still be completed).
 */
public record HabitStats(int scheduledDays, int missedDays, int completionRate) {
    public static final HabitStats EMPTY = new HabitStats(0, 0, 0);
}
