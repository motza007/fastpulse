package com.pmdeveloper.fastpulse;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.pmdeveloper.fastpulse.FastModels.FastPlan;

public class FastWidgetProvider extends AppWidgetProvider {

    public static void pushUpdate(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, FastWidgetProvider.class));
        if (ids != null && ids.length > 0) {
            updateAll(ctx, mgr, ids);
        }
    }

    private static void updateAll(Context ctx, AppWidgetManager mgr, int[] ids) {
        boolean fasting = FastRepository.isFasting(ctx);
        FastPlan plan = FastRepository.getPlan(ctx);
        int water = FastRepository.getWaterMlToday(ctx);
        long now = System.currentTimeMillis();

        String timerTxt = fasting
                ? FastCore.formatHms(FastCore.elapsedMs(FastRepository.getStartMs(ctx), now))
                : ("Goal " + plan.goalHours + "h");
        String subTxt = (fasting ? "Fasting" : "Eating Window") + "  •  Water " + water + " ml";

        Intent openIntent = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        for (int id : ids) {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_fastpulse);
            rv.setTextViewText(R.id.widget_title, "FastPulse • " + plan.code);
            rv.setTextViewText(R.id.widget_timer, timerTxt);
            rv.setTextViewText(R.id.widget_sub, subTxt);
            rv.setOnClickPendingIntent(R.id.widget_root, pi);
            mgr.updateAppWidget(id, rv);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateAll(context, appWidgetManager, appWidgetIds);
    }
}
