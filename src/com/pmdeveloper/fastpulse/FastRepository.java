package com.pmdeveloper.fastpulse;

import android.content.Context;
import android.content.SharedPreferences;

import com.pmdeveloper.fastpulse.FastModels.FastPlan;
import com.pmdeveloper.fastpulse.FastModels.FastSession;
import com.pmdeveloper.fastpulse.FastModels.WeightLog;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Local JSON persistence for active fasting timer, plan, hydration total, history, and weight logs.
 */
public final class FastRepository {

    private static final String PREFS = "fastpulse_data";
    private static final String KEY_ACTIVE = "is_fasting";
    private static final String KEY_START_MS = "fast_start_ms";
    private static final String KEY_PLAN = "fast_plan";
    private static final String KEY_WATER_DATE = "water_date";
    private static final String KEY_WATER_ML = "water_ml";
    private static final String KEY_WATER_GOAL = "water_goal";
    private static final String KEY_HISTORY = "fast_history_json";
    private static final String KEY_WEIGHTS = "weight_logs_json";

    private FastRepository() {}

    private static SharedPreferences p(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isFasting(Context ctx) {
        return p(ctx).getBoolean(KEY_ACTIVE, false);
    }

    public static long getStartMs(Context ctx) {
        return p(ctx).getLong(KEY_START_MS, System.currentTimeMillis());
    }

    public static FastPlan getPlan(Context ctx) {
        String code = p(ctx).getString(KEY_PLAN, FastPlan.CLASSIC_16_8.name());
        try { return FastPlan.valueOf(code); } catch (Throwable t) { return FastPlan.CLASSIC_16_8; }
    }

    public static void setPlan(Context ctx, FastPlan plan) {
        p(ctx).edit().putString(KEY_PLAN, plan.name()).apply();
    }

    public static void startFast(Context ctx, long startMs, FastPlan plan) {
        p(ctx).edit()
                .putBoolean(KEY_ACTIVE, true)
                .putLong(KEY_START_MS, startMs)
                .putString(KEY_PLAN, plan.name())
                .apply();
    }

    public static void stopFastAndSave(Context ctx, long endMs) {
        boolean active = isFasting(ctx);
        if (!active) return;
        long start = getStartMs(ctx);
        FastPlan plan = getPlan(ctx);
        boolean completed = (endMs - start) >= plan.goalHours * 3600_000L * 0.8;
        List<FastSession> hist = loadHistory(ctx);
        hist.add(0, new FastSession(start, endMs, plan.goalHours, completed));
        if (hist.size() > 120) hist = hist.subList(0, 120);
        saveHistory(ctx, hist);
        p(ctx).edit().putBoolean(KEY_ACTIVE, false).apply();
    }

    public static int getWaterMlToday(Context ctx) {
        String today = FastCore.todayKey();
        if (!today.equals(p(ctx).getString(KEY_WATER_DATE, ""))) {
            p(ctx).edit().putString(KEY_WATER_DATE, today).putInt(KEY_WATER_ML, 0).apply();
            return 0;
        }
        return p(ctx).getInt(KEY_WATER_ML, 0);
    }

    public static int addWaterMl(Context ctx, int deltaMl) {
        int curr = getWaterMlToday(ctx);
        int next = Math.max(0, curr + deltaMl);
        p(ctx).edit().putString(KEY_WATER_DATE, FastCore.todayKey()).putInt(KEY_WATER_ML, next).apply();
        return next;
    }

    public static int getWaterGoalMl(Context ctx) {
        return p(ctx).getInt(KEY_WATER_GOAL, FastCore.DEFAULT_WATER_GOAL_ML);
    }

    public static List<FastSession> loadHistory(Context ctx) {
        List<FastSession> out = new ArrayList<>();
        String raw = p(ctx).getString(KEY_HISTORY, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                FastSession fs = new FastSession(
                        o.getLong("startMs"), o.getLong("endMs"), o.getInt("goalHours"), o.optBoolean("completed", true));
                out.add(fs);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static void saveHistory(Context ctx, List<FastSession> hist) {
        try {
            JSONArray arr = new JSONArray();
            for (FastSession f : hist) {
                JSONObject o = new JSONObject();
                o.put("startMs", f.startMs);
                o.put("endMs", f.endMs);
                o.put("goalHours", f.goalHours);
                o.put("completed", f.completed);
                arr.put(o);
            }
            p(ctx).edit().putString(KEY_HISTORY, arr.toString()).apply();
        } catch (Throwable ignored) {}
    }

    public static List<WeightLog> loadWeights(Context ctx) {
        List<WeightLog> out = new ArrayList<>();
        String raw = p(ctx).getString(KEY_WEIGHTS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new WeightLog(o.getString("date"), o.getDouble("kg")));
            }
        } catch (Throwable ignored) {}
        return out;
    }

    public static void addWeight(Context ctx, double kg) {
        List<WeightLog> list = loadWeights(ctx);
        list.add(0, new WeightLog(FastCore.todayKey(), kg));
        if (list.size() > 90) list = list.subList(0, 90);
        try {
            JSONArray arr = new JSONArray();
            for (WeightLog w : list) {
                JSONObject o = new JSONObject();
                o.put("date", w.dateKey);
                o.put("kg", w.kg);
                arr.put(o);
            }
            p(ctx).edit().putString(KEY_WEIGHTS, arr.toString()).apply();
        } catch (Throwable ignored) {}
    }
}
