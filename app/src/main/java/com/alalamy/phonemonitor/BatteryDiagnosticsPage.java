package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

/** Read-only battery diagnostics based only on values exposed by Android. */
final class BatteryDiagnosticsPage {
    private final Activity activity;
    private AlertDialog dialog;
    private TextView report;

    BatteryDiagnosticsPage(Activity activity) { this.activity = activity; }

    void show() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));
        root.setBackgroundColor(Color.rgb(7, 14, 25));

        TextView heading = text("تشخيص البطارية", 21, Color.WHITE, true);
        root.addView(heading, match());

        TextView note = text("قراءات مباشرة من Android لمتابعة البطارية. لا ينفذ التطبيق اختبار سعة أو صحة معمليًا، وقد تختلف البيانات المتاحة حسب الهاتف.", 12, Color.rgb(160, 179, 198), false);
        LinearLayout.LayoutParams np = match();
        np.topMargin = dp(8);
        root.addView(note, np);

        report = text("", 14, Color.rgb(230, 240, 250), false);
        report.setPadding(dp(15), dp(16), dp(15), dp(16));
        report.setBackground(panel());
        LinearLayout.LayoutParams rp = match();
        rp.topMargin = dp(16);
        root.addView(report, rp);

        Button refresh = button("تحديث القراءات");
        refresh.setOnClickListener(v -> refresh());
        LinearLayout.LayoutParams bp = match();
        bp.topMargin = dp(12);
        root.addView(refresh, bp);

        Button share = button("مشاركة تقرير البطارية");
        share.setOnClickListener(v -> shareReport());
        LinearLayout.LayoutParams shareParams = match();
        shareParams.topMargin = dp(8);
        root.addView(share, shareParams);

        Button settings = button("فتح إعدادات البطارية");
        settings.setOnClickListener(v -> {
            try { activity.startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)); }
            catch (Exception e) {
                try { activity.startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                catch (Exception ignored) { }
            }
        });
        LinearLayout.LayoutParams sp = match();
        sp.topMargin = dp(8);
        root.addView(settings, sp);

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(root);
        dialog = new AlertDialog.Builder(activity)
                .setTitle("العالمي • فخرى العالمى")
                .setView(scroll)
                .setNegativeButton("إغلاق", null)
                .create();
        dialog.show();
        refresh();
    }

    private void refresh() {
        Intent battery = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) {
            report.setText("تعذر قراءة بيانات البطارية من النظام.");
            return;
        }

        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        String percent = level >= 0 && scale > 0
                ? String.format(Locale.getDefault(), "%.0f%%", level * 100f / scale)
                : "غير متاح";

        int temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        String temperature = temp >= 0
                ? String.format(Locale.getDefault(), "%.1f °م", temp / 10f) : "غير متاح";
        int voltage = battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
        String voltageText = voltage > 0 ? voltage + " mV" : "غير متاح";

        int health = battery.getIntExtra(BatteryManager.EXTRA_HEALTH, -1);
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        int plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);

        BatteryManager manager = (BatteryManager) activity.getSystemService(Activity.BATTERY_SERVICE);
        String current = "غير متاح من الجهاز";
        if (manager != null && Build.VERSION.SDK_INT >= 21) {
            int microAmps = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            if (microAmps != Integer.MIN_VALUE && microAmps != 0) {
                current = String.format(Locale.getDefault(), "%.0f mA (قيمة مطلقة)",
                        Math.abs(microAmps) / 1000.0);
            }
        }

        String time = "غير متاح";
        if (manager != null && Build.VERSION.SDK_INT >= 28
                && status == BatteryManager.BATTERY_STATUS_CHARGING) {
            long millis = manager.computeChargeTimeRemaining();
            if (millis >= 0) time = formatDuration(millis);
        }

        StringBuilder out = new StringBuilder();
        out.append("مستوى الشحن: ").append(percent).append('\n')
                .append("حالة البطارية: ").append(statusName(status)).append('\n')
                .append("مصدر الطاقة: ").append(plugName(plugged)).append('\n')
                .append("درجة الحرارة: ").append(temperature).append('\n')
                .append("جهد البطارية: ").append(voltageText).append('\n')
                .append("التيار اللحظي: ").append(current).append('\n')
                .append("الحالة التي يبلغ عنها النظام: ").append(healthName(health)).append('\n')
                .append("الوقت التقريبي حتى الامتلاء: ").append(time)
                .append("\n\nآخر تحديث: ").append(java.text.DateFormat.getTimeInstance().format(new java.util.Date()))
                .append("\n\nتنبيه: قراءة الحرارة والجهد والتيار لحظية، ولا تثبت وحدها سلامة البطارية أو سعتها الفعلية.");
        report.setText(out.toString());
    }

    private void shareReport() {
        if (report == null || report.getText().length() == 0) {
            refresh();
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "تقرير البطارية - العالمي");
        send.putExtra(Intent.EXTRA_TEXT, "فخرى العالمى • تشخيص البطارية\\n\\n" + report.getText());
        try {
            activity.startActivity(Intent.createChooser(send, "مشاركة تقرير البطارية"));
        } catch (Exception ignored) { }
    }

    private String statusName(int value) {
        switch (value) {
            case BatteryManager.BATTERY_STATUS_CHARGING: return "قيد الشحن";
            case BatteryManager.BATTERY_STATUS_DISCHARGING: return "تستهلك الطاقة";
            case BatteryManager.BATTERY_STATUS_FULL: return "ممتلئة";
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING: return "غير قيد الشحن";
            default: return "غير معروف";
        }
    }

    private String healthName(int value) {
        switch (value) {
            case BatteryManager.BATTERY_HEALTH_GOOD: return "جيدة حسب تقرير النظام";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "حرارة مرتفعة";
            case BatteryManager.BATTERY_HEALTH_DEAD: return "النظام يبلغ عن حالة غير سليمة";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "جهد مرتفع";
            case BatteryManager.BATTERY_HEALTH_COLD: return "درجة حرارة منخفضة";
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE: return "النظام يبلغ عن عطل";
            default: return "غير متاحة";
        }
    }

    private String plugName(int value) {
        if (value == 0) return "غير متصل بالشاحن";
        if ((value & BatteryManager.BATTERY_PLUGGED_AC) != 0) return "شاحن كهرباء";
        if ((value & BatteryManager.BATTERY_PLUGGED_USB) != 0) return "USB";
        if (Build.VERSION.SDK_INT >= 17
                && (value & BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0) return "شحن لاسلكي";
        return "مصدر طاقة خارجي";
    }

    private String formatDuration(long millis) {
        long minutes = millis / 60000L;
        return String.format(Locale.getDefault(), "%d ساعة و%d دقيقة", minutes / 60, minutes % 60);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView v = new TextView(activity);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.RIGHT);
        v.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return v;
    }

    private Button button(String value) {
        Button b = new Button(activity);
        b.setText(value);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackground(panel());
        return b;
    }

    private GradientDrawable panel() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.rgb(19, 34, 52));
        d.setCornerRadius(dp(16));
        d.setStroke(dp(1), Color.rgb(0, 145, 170));
        return d;
    }

    private LinearLayout.LayoutParams match() { return new LinearLayout.LayoutParams(-1, -2); }
    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
