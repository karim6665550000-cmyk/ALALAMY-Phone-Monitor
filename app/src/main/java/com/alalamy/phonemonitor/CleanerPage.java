package com.alalamy.phonemonitor;

import android.app.ActivityManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/** يعرض استخدام RAM ويطلب من ART جمع الكائنات غير المستخدمة داخل التطبيق فقط. */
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
        root.addView(ui.title("مراقبة ذاكرة RAM"));

        ui.card(root, "ذاكرة الوصول العشوائي", "RAM",
                "مراقبة الذاكرة المستخدمة والمتاحة على مستوى الهاتف.");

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
        memoryBar.setProgressTintList(ColorStateList.valueOf(Ui.BLUE));
        memoryBar.setProgressBackgroundTintList(ColorStateList.valueOf(Ui.LINE));
        summary.addView(memoryBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(9)));

        usedValue = ui.label("المستخدمة: --", 15, Ui.INK, true);
        availableValue = ui.label("المتاحة: --", 14, Ui.MUTED, false);
        totalValue = ui.label("الإجمالي: --", 14, Ui.MUTED, false);
        summary.addView(usedValue, ui.spaced(13, 4));
        summary.addView(availableValue, ui.spaced(2, 4));
        summary.addView(totalValue, ui.spaced(2, 0));
        root.addView(summary, ui.spaced(0, 12));

        root.addView(ui.button("تحسين ذاكرة تطبيق العالمي", this::optimizeAppMemory));
        root.addView(ui.button("تحديث قياس RAM", this::refreshMemory));

        ui.card(root, "معلومة مهمة", "Android يدير RAM تلقائياً",
                "لا تستطيع التطبيقات العادية إغلاق تطبيقات أخرى بالقوة. التحسين يطلب من النظام جمع الذاكرة غير المستخدمة داخل تطبيق العالمي فقط، ولا يضمن زيادة RAM المتاحة على مستوى الهاتف.");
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

    private void optimizeAppMemory() {
        Runtime.getRuntime().gc();
        System.runFinalization();
        Toast.makeText(activity,
                "تم طلب تحسين ذاكرة تطبيق العالمي. أندرويد يدير بقية RAM تلقائياً.",
                Toast.LENGTH_LONG).show();
        root.postDelayed(this::refreshMemory, 350);
    }
}
