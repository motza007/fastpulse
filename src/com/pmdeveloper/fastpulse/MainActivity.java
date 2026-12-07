package com.pmdeveloper.fastpulse;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.pmdeveloper.fastpulse.FastCanvasViews.FastBackdropView;
import com.pmdeveloper.fastpulse.FastCanvasViews.MetabolicRingView;
import com.pmdeveloper.fastpulse.FastModels.FastPlan;
import com.pmdeveloper.fastpulse.FastModels.FastSession;
import com.pmdeveloper.fastpulse.FastModels.MetabolicStage;
import com.pmdeveloper.fastpulse.FastModels.WeightLog;

import java.io.File;
import java.util.List;

public class MainActivity extends Activity {

    private FastTheme theme;
    private boolean isThai;
    private ProEntitlementManager proManager;
    private AdMobRewardedManager adManager;

    private MetabolicRingView ringView;
    private TextView statusPill;
    private TextView waterText;
    private ProgressBar waterBar;
    private TextView statsLine;

    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            updateLiveTimer();
            ticker.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        adManager = new AdMobRewardedManager(this);
        proManager = new ProEntitlementManager(this, (isPro, msg) -> {
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshTopPill();
        });
        adManager.initAndRequestConsent(this);

        rebuildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ticker.removeCallbacks(tickRunnable);
        ticker.post(tickRunnable);
    }

    @Override
    protected void onPause() {
        ticker.removeCallbacks(tickRunnable);
        super.onPause();
    }

    private void rebuildUi() {
        isThai = AppLang.isThai(this);
        boolean dark = AppLang.isDark(this);
        theme = new FastTheme(dark);

        Window w = getWindow();
        w.setStatusBarColor(theme.surfaceBg);
        w.setNavigationBarColor(theme.surfaceBg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.addView(new FastBackdropView(this, dark),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        int pad = FastTheme.dp(this, 14f);
        outer.setPadding(pad, FastTheme.dp(this, 12f), pad, FastTheme.dp(this, 12f));

        outer.addView(buildTopBar());
        outer.addView(buildFastingHeroCard(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        outer.addView(buildHydrationCard());
        outer.addView(buildInsightsStrip());

        root.addView(outer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        refreshTopPill();
        updateLiveTimer();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barLp.bottomMargin = FastTheme.dp(this, 10f);
        bar.setLayoutParams(barLp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(FastTheme.dp(this, 36f), FastTheme.dp(this, 36f));
        lLp.rightMargin = FastTheme.dp(this, 9f);
        bar.addView(logo, lLp);

        TextView title = new TextView(this);
        title.setText("FastPulse");
        title.setTextColor(theme.ink);
        title.setTextSize(19f);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusPill = new TextView(this);
        statusPill.setTextColor(theme.ink);
        statusPill.setTextSize(11.5f);
        statusPill.setBackground(theme.pillDrawable(this, false));
        statusPill.setPadding(FastTheme.dp(this, 10f), FastTheme.dp(this, 5f), FastTheme.dp(this, 10f), FastTheme.dp(this, 5f));
        statusPill.setOnClickListener(v -> showSubscriptionDialog());
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.rightMargin = FastTheme.dp(this, 8f);
        bar.addView(statusPill, pLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        int sz = FastTheme.dp(this, 42f);
        ImageView mIc = new ImageView(this);
        mIc.setImageResource(R.drawable.ic_menu);
        mIc.setColorFilter(theme.ink);
        menuBtn.addView(mIc, new FrameLayout.LayoutParams(FastTheme.dp(this, 22f), FastTheme.dp(this, 22f), Gravity.CENTER));
        menuBtn.setOnClickListener(this::openOverflowMenu);
        bar.addView(menuBtn, new LinearLayout.LayoutParams(sz, sz));
        return bar;
    }

    private LinearLayout buildFastingHeroCard() {
        boolean fasting = FastRepository.isFasting(this);
        FastPlan plan = FastRepository.getPlan(this);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(theme.cardDrawable(this, 20f));
        int p = FastTheme.dp(this, 12f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.bottomMargin = FastTheme.dp(this, 9f);
        card.setLayoutParams(lp);

        ringView = new MetabolicRingView(this, theme.dark);
        card.addView(ringView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = FastTheme.dp(this, 8f);

        LinearLayout toggleBtn = theme.buildSatinButton(this,
                fasting ? R.drawable.ic_stop : R.drawable.ic_play,
                fasting ? AppLang.t(isThai, "จบฟาสต์", "End Fast")
                        : AppLang.t(isThai, "เริ่มฟาสต์", "Start Fast"),
                true);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f);
        b1.rightMargin = FastTheme.dp(this, 6f);
        toggleBtn.setOnClickListener(v -> {
            long now = System.currentTimeMillis();
            if (FastRepository.isFasting(this)) {
                FastRepository.stopFastAndSave(this, now);
                Toast.makeText(this, AppLang.t(isThai, "บันทึกสถิติเรียบร้อย", "Fast saved"), Toast.LENGTH_SHORT).show();
            } else {
                FastRepository.startFast(this, now, FastRepository.getPlan(this));
            }
            FastWidgetProvider.pushUpdate(this);
            rebuildUi();
        });
        row.addView(toggleBtn, b1);

        LinearLayout planBtn = theme.buildSatinButton(this, R.drawable.ic_timer,
                isThai ? plan.labelTh : plan.labelEn, false);
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        planBtn.setOnClickListener(v -> openPlanPicker());
        row.addView(planBtn, b2);

        card.addView(row, rLp);
        return card;
    }

    private LinearLayout buildHydrationCard() {
        int ml = FastRepository.getWaterMlToday(this);
        int goal = FastRepository.getWaterGoalMl(this);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 18f));
        int p = FastTheme.dp(this, 12f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.bottomMargin = FastTheme.dp(this, 9f);
        card.setLayoutParams(cLp);

        waterText = new TextView(this);
        waterText.setText(AppLang.t(isThai, "ดื่มน้ำวันนี้: ", "Hydration Today: ") + ml + " / " + goal + " ml");
        waterText.setTextColor(theme.waterBlue);
        waterText.setTextSize(14.5f);
        waterText.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        card.addView(waterText);

        waterBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        waterBar.setMax(goal);
        waterBar.setProgress(Math.min(goal, ml));
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, FastTheme.dp(this, 10f));
        pbLp.topMargin = FastTheme.dp(this, 6f);
        pbLp.bottomMargin = FastTheme.dp(this, 8f);
        card.addView(waterBar, pbLp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout w250 = theme.buildSatinButton(this, R.drawable.ic_plus, "+250 ml", true);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = FastTheme.dp(this, 6f);
        w250.setOnClickListener(v -> addWater(250));
        row.addView(w250, lp1);

        LinearLayout w500 = theme.buildSatinButton(this, R.drawable.ic_plus, "+500 ml", false);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.rightMargin = FastTheme.dp(this, 6f);
        w500.setOnClickListener(v -> addWater(500));
        row.addView(w500, lp2);

        LinearLayout wtBtn = theme.buildSatinButton(this, R.drawable.ic_edit,
                AppLang.t(isThai, "น้ำหนัก", "Weight"), false);
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        wtBtn.setOnClickListener(v -> openWeightPrompt());
        row.addView(wtBtn, lp3);

        card.addView(row);
        return card;
    }

    private LinearLayout buildInsightsStrip() {
        List<FastSession> hist = FastRepository.loadHistory(this);
        List<WeightLog> wlogs = FastRepository.loadWeights(this);
        int doneCount = FastCore.countCompletedFasts(hist);
        String lastWt = wlogs.isEmpty() ? "--" : (wlogs.get(0).kg + " kg");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(theme.cardDrawable(this, 16f));
        int p = FastTheme.dp(this, 11f);
        card.setPadding(p, p, p, p);

        statsLine = new TextView(this);
        statsLine.setText(AppLang.t(isThai,
                "สำเร็จ " + doneCount + " รอบ  •  น้ำหนักล่าสุด " + lastWt,
                "Completed: " + doneCount + " fasts  •  Weight: " + lastWt));
        statsLine.setTextColor(theme.ink);
        statsLine.setTextSize(13f);
        card.addView(statsLine, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout expBtn = theme.buildSatinButton(this, R.drawable.ic_share,
                AppLang.t(isThai, "สถิติ / Excel", "Insights"), false);
        expBtn.setOnClickListener(v -> openInsightsOrExport());
        card.addView(expBtn);
        return card;
    }

    private void addWater(int ml) {
        int next = FastRepository.addWaterMl(this, ml);
        int goal = FastRepository.getWaterGoalMl(this);
        if (waterText != null) {
            waterText.setText(AppLang.t(isThai, "ดื่มน้ำวันนี้: ", "Hydration Today: ") + next + " / " + goal + " ml");
        }
        if (waterBar != null) {
            waterBar.setProgress(Math.min(goal, next));
        }
        FastWidgetProvider.pushUpdate(this);
    }

    private void updateLiveTimer() {
        if (ringView == null) return;
        boolean fasting = FastRepository.isFasting(this);
        FastPlan plan = FastRepository.getPlan(this);
        if (!fasting) {
            ringView.updateState(0f, "00:00:00",
                    AppLang.t(isThai, "พร้อมเริ่มรอบใหม่", "Ready to Fast"),
                    (isThai ? plan.labelTh : plan.labelEn) + " • Zero Account");
            return;
        }
        long now = System.currentTimeMillis();
        long start = FastRepository.getStartMs(this);
        long el = FastCore.elapsedMs(start, now);
        float prog = FastCore.progressRatio(start, plan.goalHours, now);
        MetabolicStage st = FastCore.stageForHours(FastCore.elapsedHours(start, now));
        ringView.updateState(prog, FastCore.formatHms(el),
                isThai ? st.titleTh : st.titleEn,
                AppLang.t(isThai, "แผน " + plan.code + " • เป้าหมาย " + plan.goalHours + " ชม.",
                        plan.code + " Plan • Goal " + plan.goalHours + "h"));
    }

    private void openPlanPicker() {
        FastPlan[] plans = FastPlan.values();
        String[] labels = new String[plans.length];
        for (int i = 0; i < plans.length; i++) {
            labels[i] = (isThai ? plans[i].labelTh : plans[i].labelEn) + " (" + plans[i].goalHours + "h)";
        }
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "เลือกตารางทำ IF", "Select Fasting Schedule"))
                .setItems(labels, (d, idx) -> {
                    FastRepository.setPlan(this, plans[idx]);
                    FastWidgetProvider.pushUpdate(this);
                    rebuildUi();
                })
                .show();
    }

    private void openWeightPrompt() {
        EditText et = new EditText(this);
        et.setHint("65.5");
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "บันทึกน้ำหนัก (กก.)", "Log Body Weight (kg)"))
                .setView(et)
                .setNegativeButton(AppLang.t(isThai, "ยกเลิก", "Cancel"), null)
                .setPositiveButton(AppLang.t(isThai, "บันทึก", "Save"), (d, w) -> {
                    try {
                        double kg = Double.parseDouble(et.getText().toString().trim());
                        FastRepository.addWeight(this, kg);
                        rebuildUi();
                    } catch (Throwable ignored) {}
                })
                .show();
    }

    private void openInsightsOrExport() {
        if (!proManager.canAccessInsights()) {
            new AlertDialog.Builder(this)
                    .setTitle(AppLang.t(isThai, "ปลดล็อกกราฟสถิติ & Excel (.xlsx)", "Unlock Deep Insights & Excel (.xlsx)"))
                    .setMessage(AppLang.t(isThai,
                            "ดูวิดีโอสั้นเพื่อส่งออก Excel (.xlsx) ฟรี 48 ชม. หรือสมัคร Pro เพื่อเข้าถึงไม่จำกัด",
                            "Watch a short video to unlock 48h Excel (.xlsx) trend export, or subscribe to FastPulse Pro."))
                    .setNegativeButton(AppLang.t(isThai, "ดูแพ็กเกจ Pro", "View Pro"), (d, w) -> showSubscriptionDialog())
                    .setPositiveButton(AppLang.t(isThai, "ดูโฆษณา 48 ชม.", "Watch Ad (48h)"), (d, w) ->
                            adManager.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
                                @Override
                                public void onRewardGranted() {
                                    proManager.grant48hInsightPass();
                                    exportExcelNow();
                                }

                                @Override
                                public void onAdUnavailable() {
                                    Toast.makeText(MainActivity.this,
                                            AppLang.t(isThai, "โฆษณายังไม่พร้อม โปรดลองอีกครั้งในครู่เดียว",
                                                    "Ad loading, please try shortly"),
                                            Toast.LENGTH_SHORT).show();
                                }
                            }))
                    .show();
            return;
        }
        exportExcelNow();
    }

    private void exportExcelNow() {
        try {
            File out = new File(FastShareProvider.getExportsDir(this),
                    "fastpulse_log_" + System.currentTimeMillis() + ".xlsx");
            FastExcelExporter.writeToFile(out, FastRepository.loadHistory(this), FastRepository.loadWeights(this), isThai);
            Uri uri = FastShareProvider.buildUri(out.getName());
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, AppLang.t(isThai, "ส่งออกสถิติ IF (.xlsx)", "Share FastPulse Excel")));
        } catch (Exception ex) {
            Toast.makeText(this, "Export error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, AppLang.t(isThai, "เลือกแผน IF (16:8 / 18:6 / OMAD)", "Fasting Plans"));
        popup.getMenu().add(0, 2, 1, AppLang.t(isThai, "ส่งออก Excel (.xlsx)", "Export Excel Log (.xlsx)"));
        popup.getMenu().add(0, 3, 2, AppLang.t(isThai, "เปลี่ยนภาษา: ไทย / EN", "Language: EN / ไทย"));
        popup.getMenu().add(0, 4, 3, AppLang.t(isThai, "สลับธีม: สว่าง / มืด", "Toggle Light / Dark"));
        popup.getMenu().add(0, 5, 4, AppLang.t(isThai, "FastPulse Pro Subscription", "FastPulse Pro Subscription"));
        popup.getMenu().add(0, 6, 5, AppLang.t(isThai, "กู้คืนการซื้อ (Restore)", "Restore Purchase"));

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: openPlanPicker(); return true;
                case 2: openInsightsOrExport(); return true;
                case 3: AppLang.toggleLang(this); rebuildUi(); return true;
                case 4: AppLang.toggleDark(this); rebuildUi(); return true;
                case 5: showSubscriptionDialog(); return true;
                case 6: proManager.restorePurchases(true); return true;
                default: return false;
            }
        });
        popup.show();
    }

    private void showSubscriptionDialog() {
        if (proManager.isPro()) {
            Toast.makeText(this, AppLang.t(isThai, "คุณใช้งาน FastPulse Pro อยู่แล้ว", "FastPulse Pro active"),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String mo = proManager.getMonthlyLabel(isThai);
        String yr = proManager.getYearlyLabel(isThai);
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "FastPulse Pro • สถิติเผาผลาญ & Excel", "FastPulse Pro • Unlimited Insights"))
                .setMessage(AppLang.t(isThai,
                        "ปลดล็อกกราฟคีโตซิส 48 ชม.+ และการส่งออก Excel ไม่จำกัด ไร้วิดีโอคั่น\nรายเดือน: " + mo + "  |  รายปี (คุ้มสุด): " + yr,
                        "Unlock unlimited metabolic insights, weight trends, and Excel exports with zero ad gates.\nMonthly: " + mo + "  |  Yearly: " + yr))
                .setNeutralButton(AppLang.t(isThai, "รายเดือน " + mo, "Monthly " + mo),
                        (d, w) -> proManager.launchSubscriptionFlow(this, false, isThai))
                .setPositiveButton(AppLang.t(isThai, "รายปี " + yr, "Yearly " + yr),
                        (d, w) -> proManager.launchSubscriptionFlow(this, true, isThai))
                .setNegativeButton(AppLang.t(isThai, "ปิด", "Close"), null)
                .show();
    }

    private void refreshTopPill() {
        if (statusPill == null) return;
        statusPill.setText(proManager.isPro() ? "PRO" : AppLang.t(isThai, "ออฟไลน์ 100%", "Zero Account"));
    }

    @Override
    protected void onDestroy() {
        ticker.removeCallbacks(tickRunnable);
        if (proManager != null) proManager.destroy();
        super.onDestroy();
    }
}
