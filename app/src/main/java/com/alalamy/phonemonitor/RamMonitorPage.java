package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** شاشة مستقلة لقراءة ذاكرة النظام دون ادعاء إغلاق تطبيقات أخرى. */
final class RamMonitorPage {
    private final Activity activity;
    private TextView result;

    RamMonitorPage(Activity activity) { this.activity = activity; }

    void show() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(18);
        layout.setPadding(pad, pad, pad, pad);
        layout.setBackgroundColor(Color.rgb(17, 25, 39));

        TextView heading = new TextView(activity);
        heading.setText("مراقبة ذاكرة الوصول العشوائي RAM");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(18);
        heading.setGravity(Gravity.RIGHT);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(heading);

        result = new TextView(activity);
        result.setTextColor(Color.rgb(0, 210, 185));
        result.setTextSize(16);
        result.setGravity(Gravity.RIGHT);
        result.setPadding(dp(14), dp(18), dp(14), dp(18));
        GradientDrawable panel = new GradientDrawable();
        panel.setColor(Color.rgb(22, 34, 52));
        panel.setCornerRadius(dp(16));
        result.setBackground(panel);
        LinearLayout.LayoutParams rp = params();
        rp.topMargin = dp(14);
        layout.addView(result, rp);

        TextView note = new TextView(activity);
        note.setText("هذه قراءة لاستهلاك الذاكرة على مستوى النظام. أندرويد يدير RAM تلقائيًا؛ إغلاق التطبيقات بالقوة ليس تنظيفًا مضمونًا وقد يزيد استهلاك البطارية.");
        note.setTextColor(Color.rgb(151, 166, 187));
        note.setTextSize(12);
        note.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams np = params();
        np.topMargin = dp(12);
        layout.addView(note, np);

        Button refresh = new Button(activity);
        refresh.setText("تحديث القياس");
        refresh.setAllCaps(false);
        refresh.setTextColor(Color.WHITE);
        refresh.setTextSize(14);
        GradientDrawable buttonShape = new GradientDrawable();
        buttonShape.setColor(Color.rgb(0, 145, 150));
        buttonShape.setCornerRadius(dp(14));
        refresh.setBackground(buttonShape);
        refresh.setOnClickListener(v -> update());
        LinearLayout.LayoutParams bp = params();
        bp.topMargin = dp(12);
        layout.addView(refresh, bp);

        update();
        new AlertDialog.Builder(activity).setTitle("مراقبة الذاكرة • العالمي")
                .setView(layout).setNegativeButton("إغلاق", null).show();
    }

    private void update() {
        ActivityManager manager = (ActivityManager) activity.getSystemService(Activity.ACTIVITY_SERVICE);
        if (manager == null) {
            result.setText("تعذر الوصول إلى معلومات الذاكرة على هذا الجهاز.");
            return;
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        long total = info.totalMem;
        long available = info.availMem;
        long used = Math.max(0, total - available);
        double percent = total > 0 ? used * 100.0 / total : 0;
        result.setText(String.format(Locale.getDefault(),
                "المستخدم: %.2f GB\nالمتاح: %.2f GB\nالإجمالي: %.2f GB\nنسبة الاستخدام التقريبية: %.0f%%\nحالة الذاكرة: %s",
                used / 1073741824.0, available / 1073741824.0,
                total / 1073741824.0, percent,
                info.lowMemory ? "الذاكرة المتاحة منخفضة" : "طبيعية حسب تقرير النظام"));
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams params() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }
}
