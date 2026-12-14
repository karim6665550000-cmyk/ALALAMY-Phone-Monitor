package com.alalamy.phonemonitor;

import android.app.Activity;
import android.content.Context;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.Environment;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Brief sci-fi system scan shown before opening every dashboard tool. */
public final class DiagnosticLaunch {
    private DiagnosticLaunch() {}

    public static void show(Activity activity, String toolName, Runnable launch) {
        if (activity == null || activity.isFinishing()) { launch.run(); return; }
        int bg = Color.rgb(4, 10, 20);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(activity, 22), dp(activity, 24), dp(activity, 22), dp(activity, 24));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(5, 18, 36), Color.rgb(4, 8, 17), Color.rgb(0, 35, 48)}));

        CodeRainView rain = new CodeRainView(activity);
        android.widget.FrameLayout frame = new android.widget.FrameLayout(activity);
        frame.addView(rain, new android.widget.FrameLayout.LayoutParams(-1, -1));

        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(activity, 18), dp(activity, 22), dp(activity, 18), dp(activity, 22));
        GradientDrawable panelBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.argb(232, 12, 31, 51), Color.argb(238, 5, 17, 31)});
        panelBg.setCornerRadius(dp(activity, 22));
        panelBg.setStroke(dp(activity, 1), Color.rgb(0, 173, 190));
        panel.setBackground(panelBg);
        panel.setElevation(dp(activity, 8));

        TextView brand = text(activity, "فخرى العالمى", 23, Color.WHITE, true);
        panel.addView(brand, match());
        TextView heading = text(activity, "SYSTEM INITIALIZING", 11, Color.rgb(0, 225, 205), true);
        LinearLayout.LayoutParams hp = match(); hp.topMargin = dp(activity, 8);
        panel.addView(heading, hp);
        TextView tool = text(activity, "جاري تجهيز: " + toolName, 17, Color.WHITE, true);
        LinearLayout.LayoutParams tp = match(); tp.topMargin = dp(activity, 20);
        panel.addView(tool, tp);

        TextView model = text(activity, "الهاتف: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL,
                13, Color.rgb(205, 222, 239), false);
        LinearLayout.LayoutParams mp = match(); mp.topMargin = dp(activity, 18);
        panel.addView(model, mp);

        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        double total = fs.getTotalBytes() / 1073741824.0;
        double free = fs.getAvailableBytes() / 1073741824.0;
        double used = Math.max(0, total - free);
        TextView storage = text(activity, String.format(Locale.getDefault(),
                "التخزين: %.1f GB مستخدم • %.1f GB متاح • %.1f GB إجمالي", used, free, total),
                12, Color.rgb(0, 220, 190), true);
        LinearLayout.LayoutParams stp = match(); stp.topMargin = dp(activity, 10);
        panel.addView(storage, stp);

        android.content.Intent battery = activity.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        String percent = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) + "%" : "غير متاح";
        TextView batteryText = text(activity, "البطارية: " + percent, 13,
                Color.rgb(255, 190, 80), true);
        LinearLayout.LayoutParams bp = match(); bp.topMargin = dp(activity, 9);
        panel.addView(batteryText, bp);

        TextView codes = text(activity, "0xA1  •  DEVICE CHECK  •  MEMORY SCAN  •  POWER STATUS",
                10, Color.rgb(112, 161, 194), false);
        LinearLayout.LayoutParams cp = match(); cp.topMargin = dp(activity, 22);
        panel.addView(codes, cp);
        TextView progress = text(activity, "جارٍ تحميل واجهة الأداة...", 12,
                Color.rgb(0, 225, 205), true);
        LinearLayout.LayoutParams pp = match(); pp.topMargin = dp(activity, 16);
        panel.addView(progress, pp);

        android.widget.FrameLayout.LayoutParams panelParams = new android.widget.FrameLayout.LayoutParams(-1, -2,
                Gravity.CENTER);
        panelParams.setMargins(dp(activity, 18), dp(activity, 20), dp(activity, 18), dp(activity, 20));
        frame.addView(panel, panelParams);

        Handler handler = new Handler(Looper.getMainLooper());
        AlertDialog dialog = new AlertDialog.Builder(activity).setView(frame).setCancelable(false).create();
        Runnable finishLaunch = () -> {
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                dialogDismiss(dialog);
                launch.run();
            } else {
                dialogDismiss(dialog);
            }
        };
        dialog.setOnDismissListener(d -> {
            handler.removeCallbacks(finishLaunch);
            rain.stop();
        });
        dialog.setOnShowListener(d -> {
            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawableResource(android.R.color.transparent);
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
                w.setStatusBarColor(bg);
                w.setNavigationBarColor(bg);
            }
        });
        dialog.show();
        Window w = dialog.getWindow();
        if (w != null) w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);

        handler.postDelayed(finishLaunch, 1750);
    }

    private static TextView text(Activity a, String value, int size, int color, boolean bold) {
        TextView v = new TextView(a);
        v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return v;
    }
    private static LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(-1, -2);
    }
    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static void dialogDismiss(AlertDialog dialog) {
        if (dialog != null && dialog.isShowing()) {
            try { dialog.dismiss(); } catch (Exception ignored) {}
        }
    }

    private static final class CodeRainView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private float offset;
        private boolean running = true;
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                if (!running) return;
                offset += dp(getContext(), 1);
                invalidate();
                handler.postDelayed(this, 45);
            }
        };
        CodeRainView(Activity a) {
            super(a);
            paint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            paint.setTextSize(dp(a, 10));
            handler.post(tick);
        }
        void stop() { running = false; handler.removeCallbacks(tick); }
        @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawColor(Color.rgb(3, 9, 18));
            float stepX = dp(getContext(), 48), stepY = dp(getContext(), 24);
            String[] tokens = {"01AF", "0x7B", "1010", "SCAN", "RAM", "SYS", "A9C2", "0101"};
            for (int col = 0; col < getWidth() / stepX + 2; col++) {
                float x = col * stepX + dp(getContext(), 4);
                for (int row = -2; row < getHeight() / stepY + 3; row++) {
                    int idx = Math.abs((col * 3 + row * 5) % tokens.length);
                    float y = row * stepY + (offset % stepY);
                    paint.setColor((row + col) % 4 == 0 ? Color.argb(145, 0, 220, 190)
                            : Color.argb(82, 50, 135, 190));
                    canvas.drawText(tokens[idx], x, y, paint);
                }
            }
            paint.setColor(Color.argb(28, 0, 195, 220));
            paint.setStrokeWidth(dp(getContext(), 1));
            for (int y = 0; y < getHeight(); y += dp(getContext(), 5))
                canvas.drawLine(0, y, getWidth(), y, paint);
        }
    }
}