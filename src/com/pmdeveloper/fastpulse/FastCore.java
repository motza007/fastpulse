package com.pmdeveloper.fastpulse;

import com.pmdeveloper.fastpulse.FastModels.FastSession;
import com.pmdeveloper.fastpulse.FastModels.MetabolicStage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java timer math, metabolic stage mapping, hydration ratio, and streak computation.
 */
public final class FastCore {

    public static final int DEFAULT_WATER_GOAL_ML = 2200;

    private FastCore() {}

    public static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static long elapsedMs(long startMs, long nowMs) {
        return Math.max(0L, nowMs - startMs);
    }

    public static long remainingMs(long startMs, int goalHours, long nowMs) {
        long goalMs = goalHours * 3600_000L;
        return Math.max(0L, goalMs - elapsedMs(startMs, nowMs));
    }

    public static float progressRatio(long startMs, int goalHours, long nowMs) {
        long goalMs = Math.max(1L, goalHours * 3600_000L);
        return (float) Math.max(0.0, Math.min(1.0, elapsedMs(startMs, nowMs) / (double) goalMs));
    }

    public static double elapsedHours(long startMs, long nowMs) {
        return elapsedMs(startMs, nowMs) / 3600_000.0;
    }

    public static MetabolicStage stageForHours(double hours) {
        if (hours >= MetabolicStage.AUTOPHAGY.startHour) return MetabolicStage.AUTOPHAGY;
        if (hours >= MetabolicStage.KETOSIS.startHour) return MetabolicStage.KETOSIS;
        if (hours >= MetabolicStage.FAT_BURN.startHour) return MetabolicStage.FAT_BURN;
        if (hours >= MetabolicStage.POST_ABSORPTIVE.startHour) return MetabolicStage.POST_ABSORPTIVE;
        return MetabolicStage.FED;
    }

    public static String formatHms(long ms) {
        long totalSec = Math.max(0L, ms / 1000L);
        long h = totalSec / 3600L;
        long m = (totalSec % 3600L) / 60L;
        long s = totalSec % 60L;
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
    }

    public static int countCompletedFasts(List<FastSession> history) {
        if (history == null) return 0;
        int c = 0;
        for (FastSession f : history) {
            if (f.completed && (f.endMs - f.startMs) >= f.goalHours * 3600_000L * 0.8) {
                c++;
            }
        }
        return c;
    }

    public static float waterProgress(int waterMl, int goalMl) {
        if (goalMl <= 0) return 0f;
        return Math.max(0f, Math.min(1f, waterMl / (float) goalMl));
    }
}
