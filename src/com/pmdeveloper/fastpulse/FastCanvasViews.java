package com.pmdeveloper.fastpulse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

public final class FastCanvasViews {

    private FastCanvasViews() {}

    public static final class FastBackdropView extends View {
        private final boolean dark;
        private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public FastBackdropView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            c.drawColor(dark ? 0xFF14090D : 0xFFFFF5F3);

            float r1 = w * 0.48f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.14f, h * 0.12f, r1,
                    new int[]{dark ? 0x55F43F5E : 0x44FB7185, 0x00F43F5E},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.14f, h * 0.12f, r1, orbPaint);

            float r2 = w * 0.44f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.88f, h * 0.46f, r2,
                    new int[]{dark ? 0x44FB923C : 0x3DFDBA74, 0x00FB923C},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.88f, h * 0.46f, r2, orbPaint);

            float r3 = w * 0.40f;
            orbPaint.setShader(new RadialGradient(
                    w * 0.24f, h * 0.86f, r3,
                    new int[]{dark ? 0x330EA5E9 : 0x3338BDF8, 0x000EA5E9},
                    null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.24f, h * 0.86f, r3, orbPaint);
        }
    }

    public static final class MetabolicRingView extends View {
        private float progress = 0f;
        private String timeText = "00:00:00";
        private String stageText = "Ready";
        private String subText = "16:8 Plan";

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arcRect = new RectF();

        public MetabolicRingView(Context ctx, boolean dark) {
            super(ctx);
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeCap(Paint.Cap.ROUND);
            trackPaint.setColor(dark ? 0x33F43F5E : 0x22E11D48);

            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeCap(Paint.Cap.ROUND);
            ringPaint.setColor(0xFFF43F5E);

            timePaint.setColor(dark ? 0xFFFFF1F3 : 0xFF261118);
            timePaint.setTextAlign(Paint.Align.CENTER);
            timePaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

            stagePaint.setColor(dark ? 0xFFFB7185 : 0xFFE11D48);
            stagePaint.setTextAlign(Paint.Align.CENTER);
            stagePaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));

            subPaint.setColor(dark ? 0xFFB58E99 : 0xFF6C4852);
            subPaint.setTextAlign(Paint.Align.CENTER);
        }

        public void updateState(float progress, String timeText, String stageText, String subText) {
            this.progress = Math.max(0f, Math.min(1f, progress));
            if (timeText != null) this.timeText = timeText;
            if (stageText != null) this.stageText = stageText;
            if (subText != null) this.subText = subText;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            int size = Math.min(w, h);
            if (size <= 0) return;

            float stroke = size * 0.085f;
            trackPaint.setStrokeWidth(stroke);
            ringPaint.setStrokeWidth(stroke);

            float rad = size * 0.43f;
            float cx = w * 0.5f;
            float cy = h * 0.5f;
            arcRect.set(cx - rad, cy - rad, cx + rad, cy + rad);

            c.drawOval(arcRect, trackPaint);
            c.drawArc(arcRect, -90f, Math.max(4f, 360f * progress), false, ringPaint);

            subPaint.setTextSize(size * 0.068f);
            timePaint.setTextSize(size * 0.165f);
            stagePaint.setTextSize(size * 0.068f);

            c.drawText(subText, cx, cy - size * 0.14f, subPaint);
            c.drawText(timeText, cx, cy + size * 0.04f, timePaint);
            c.drawText(stageText, cx, cy + size * 0.15f, stagePaint);
        }
    }
}
