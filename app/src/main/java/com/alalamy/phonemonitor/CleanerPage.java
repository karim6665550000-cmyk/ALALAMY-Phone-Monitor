package com.alalamy.phonemonitor;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.os.Debug;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * يعرض استخدام RAM ويطلب من Android تقليم ذاكرة التطبيق نفسه.
 * لا يحاول إيقاف تطبيقات أخرى أو قتل عمليات النظام.
 */
class CleanerPage extends Page {
    private TextView usedValue;
    private TextView availableValue;
    private TextView totalValue;
    private TextView percentValue;
    private ProgressBar memoryBar;

    CleanerPage(MainActivity activity) { super(activity); }

    @Override void show() {
        root.removeAllViews();
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(ui.title("تنظيف ذاكرة RAM"));

        ui.card(root, "ذاكرة الوصول العشوائي", "RAM",
                "تابع الذاكرة المستخدمة والمتاحة على هاتفك.");

        LinearLayout summary = ui.column();
        summary.setPadding(ui.dp(18), ui.dp(17), ui.dp(18), ui.dp(17));
        summary.setBackground(ui.rounded(Ui.CARD, 18));
        TextView caption = ui.label("نسبة استخدام الذاكرة", 14, Ui.MUTED, true);
        summary.addView(caption);

        percentValue = ui.label("--", 28, Ui.BLUE, true);
        percentValue.setGravity(Gravity.RIGHT);
        summary.addView(percentValue, ui.spaced(8, 8));

        memoryBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        memoryBar.setMax(100);
        memoryBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.BLUE));
        memoryBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.LINE));
        summary.addView(memoryBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(9)));

        usedValue = ui.label("المستخدمة: --", 15, Ui.INK, true);
        availableValue = ui.label("المتاحة: --", 14, Ui.MUTED, false);
        totalValue = ui.label("الإجمالي: --", 14, Ui.MUTED, false);
        summary.addView(usedValue, ui.spaced(13, 4));
        summary.addView(availableValue, ui.spaced(2, 4));
        summary.addView(totalValue, ui.spaced(2, 0));
        root.addView(summary, ui.spaced(0, 12));

        root.addView(ui.button("تنظيف RAM للتطبيق وتحديث القياس", this::cleanAppMemory));
        root.addView(ui.button("تحديث قياس RAM", this::refreshMemory));

        ui.card(root, "معلومة مهمة", "Android يدير RAM تلقائياً",
                "لا يسمح أندرويد للتطبيقات العادية بإغلاق تطبيقات أخرى بالقوة. زر التنظيف يطلب من النظام تحرير الذاكرة غير المستخدمة داخل تطبيق العالمي فقط، ثم يعرض القياس الجديد.");
        refreshMemory();
    }

    private String formatMb(long bytes) {
        return String.format(java.util.Locale.US, "%.0f MB", bytes / (1024.0 * 1024.0));
    }

    private void refreshMemory() {
        if (usedValue == null || activity == null) return;
        ActivityManager manager = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) return;

        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        long total = info.totalMem;
        long available = info.availMem;
        long used = Math.max(0, total - available);
        int percent = total > 0 ? (int) Math.min(100, (used * 100L) / total) : 0;

        usedValue.setText("المستخدمة: " + formatMb(used));
        availableValue.setText("المتاحة: " + formatMb(available));
        totalValue.setText("الإجمالي: " + formatMb(total));
        percentValue.setText(percent + "%");
        memoryBar.setProgress(percent);
    }

    private void cleanAppMemory() {
        // يطلب من Dalvik/ART جمع الكائنات غير المستخدمة في عملية التطبيق الحالية فقط.
        System.runFinalization();
        Runtime.getRuntime().gc();
        if (Build.VERSION.SDK_INT >= 14) {
            activity.onTrimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN);
        }
        Toast.makeText(activity,
                "تم طلب تحسين ذاكرة تطبيق العالمي. أندرويد يدير بقية RAM تلقائياً.",
                Toast.LENGTH_LONG).show();
        root.postDelayed(this::refreshMemory, 350);
    }
}
