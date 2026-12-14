package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.Locale;

/** أدوات تنظيف آمنة: تعرض المساحة القابلة للاسترداد داخل التطبيق فقط. */
final class CleanerPage {
    private final Activity activity;
    private final int bg = Color.rgb(17, 25, 39);
    private final int white = Color.rgb(241, 246, 253);
    private final int muted = Color.rgb(151, 166, 187);
    private final int accent = Color.rgb(0, 190, 170);
    private TextView summary;

    CleanerPage(Activity activity) {
        this.activity = activity;
    }

    void show() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(16), dp(18), dp(12));
        content.setBackgroundColor(bg);

        TextView intro = text("فحص آمن للمساحة والذاكرة", 18, white, true);
        content.addView(intro);
        TextView note = text("لن نحذف صورك أو ملفاتك الشخصية أو بيانات التطبيقات الأخرى. الحذف التلقائي يقتصر على ذاكرة التخزين المؤقت الخاصة بتطبيق العالمي.", 13, muted, false);
        LinearLayout.LayoutParams np = params();
        np.topMargin = dp(8);
        content.addView(note, np);

        summary = text("", 15, accent, true);
        LinearLayout.LayoutParams sp = params();
        sp.topMargin = dp(16);
        summary.setPadding(dp(12), dp(14), dp(12), dp(14));
        summary.setBackground(roundBg());
        content.addView(summary, sp);
        updateSummary();

        addButton(content, "فحص الملفات المؤقتة", this::scanTemporaryFiles);
        addButton(content, "تنظيف الملفات المؤقتة الخاصة بالتطبيق", () ->
                new AlertDialog.Builder(activity)
                        .setTitle("تأكيد التنظيف")
                        .setMessage("سيتم حذف الملفات المؤقتة الخاصة بتطبيق العالمي فقط. لن يتم حذف الصور أو الفيديوهات أو المستندات أو بيانات التطبيقات الأخرى.")
                        .setPositiveButton("تنظيف الآن", (dialog, which) -> clearOwnCache())
                        .setNegativeButton("إلغاء", null)
                        .show());
        addButton(content, "تحليل مساحة الهاتف", () -> openSetting(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        addButton(content, "إدارة التطبيقات", () -> openSetting(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        addButton(content, "إعدادات البطارية", () -> openSetting(Settings.ACTION_BATTERY_SAVER_SETTINGS));

        ActivityManager manager = (ActivityManager) activity.getSystemService(Activity.ACTIVITY_SERVICE);
        if (manager != null) {
            ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
            manager.getMemoryInfo(info);
            double used = (info.totalMem - info.availMem) / 1073741824.0;
            double total = info.totalMem / 1073741824.0;
            TextView ram = text(String.format(Locale.getDefault(),
                    "استهلاك RAM الحالي: %.2f من %.2f GB  •  المتاح %.2f GB",
                    used, total, info.availMem / 1073741824.0), 12, muted, false);
            LinearLayout.LayoutParams rp = params();
            rp.topMargin = dp(10);
            content.addView(ram, rp);
        }

        new AlertDialog.Builder(activity).setTitle("منظف الهاتف • العالمي")
                .setView(content).setNegativeButton("إغلاق", null).show();
    }

    private void scanTemporaryFiles() {
        if (summary == null) return;
        summary.setText("جارٍ فحص الملفات المؤقتة ومساحة التخزين...");
        Toast.makeText(activity, "بدأ فحص الملفات المؤقتة", Toast.LENGTH_SHORT).show();

        Thread worker = new Thread(() -> {
            long bytes = cacheBytes(activity.getCacheDir());
            File[] external = activity.getExternalCacheDirs();
            if (external != null) {
                for (File dir : external) if (dir != null) bytes += cacheBytes(dir);
            }
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            long free = fs.getAvailableBytes();
            String result = "مساحة التخزين المتاحة: " + format(free)
                    + "\\nملفات مؤقتة خاصة بالتطبيق: " + format(bytes)
                    + "\\n\\nاكتمل الفحص. هذه الملفات تخص تطبيق العالمي فقط."
                    + "\\nلا يستطيع التطبيق مسح ذاكرة التطبيقات الأخرى تلقائيًا.";
            activity.runOnUiThread(() -> {
                if (summary != null && !activity.isFinishing()) {
                    summary.setText(result);
                    Toast.makeText(activity, "اكتمل فحص الملفات المؤقتة", Toast.LENGTH_SHORT).show();
                }
            });
        }, "AlAlamy-Cache-Scan");
        worker.setDaemon(true);
        worker.start();
    }

    private void updateSummary() {
        long bytes = cacheBytes(activity.getCacheDir());
        File[] external = activity.getExternalCacheDirs();
        if (external != null) {
            for (File dir : external) if (dir != null) bytes += cacheBytes(dir);
        }
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long free = fs.getAvailableBytes();
        summary.setText("مساحة التخزين المتاحة: " + format(free)
                + "\nملفات مؤقتة خاصة بالتطبيق: " + format(bytes)
                + "\n\nملاحظة: أندرويد لا يسمح للتطبيقات العادية بمسح ذاكرة التطبيقات الأخرى تلقائيًا.");
    }

    private void clearOwnCache() {
        long before = totalCacheBytes();
        deleteChildren(activity.getCacheDir());
        File[] external = activity.getExternalCacheDirs();
        if (external != null) for (File dir : external) if (dir != null) deleteChildren(dir);
        long after = totalCacheBytes();
        updateSummary();
        Toast.makeText(activity, "تم تنظيف ذاكرة التطبيق المؤقتة. المساحة المستردة تقريبًا "
                + format(Math.max(0, before - after)), Toast.LENGTH_LONG).show();
    }

    private long totalCacheBytes() {
        long total = cacheBytes(activity.getCacheDir());
        File[] external = activity.getExternalCacheDirs();
        if (external != null) for (File dir : external) if (dir != null) total += cacheBytes(dir);
        return total;
    }

    private long cacheBytes(File file) {
        if (file == null || !file.exists()) return 0;
        if (file.isFile()) return file.length();
        long size = 0;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) size += cacheBytes(child);
        return size;
    }

    private void deleteChildren(File directory) {
        if (directory == null || !directory.isDirectory()) return;
        File[] children = directory.listFiles();
        if (children != null) for (File child : children) deleteRecursively(child);
    }

    private void deleteRecursively(File file) {
        if (file == null) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File child : children) deleteRecursively(child);
        }
        // Cache is disposable by Android's contract; never target user Documents/Media.
        try { file.delete(); } catch (SecurityException ignored) { }
    }

    private void openSetting(String action) {
        try { activity.startActivity(new Intent(action)); }
        catch (Exception e) {
            try { activity.startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            catch (Exception ignored) {
                Toast.makeText(activity, "الإعداد غير متاح على هذا الجهاز", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void addButton(LinearLayout parent, String title, Runnable action) {
        Button button = new Button(activity);
        button.setText(title);
        button.setTextColor(white);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setColor(Color.rgb(22, 34, 52));
        shape.setCornerRadius(dp(14));
        shape.setStroke(dp(1), Color.rgb(42, 62, 86));
        button.setBackground(shape);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = params();
        p.topMargin = dp(9);
        parent.addView(button, p);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);
        view.setTypeface(android.graphics.Typeface.create("sans-serif",
                bold ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL));
        return view;
    }

    private android.graphics.drawable.GradientDrawable roundBg() {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(Color.rgb(22, 34, 52));
        d.setCornerRadius(dp(16));
        return d;
    }

    private LinearLayout.LayoutParams params() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private String format(long bytes) {
        if (bytes >= 1073741824L) return String.format(Locale.getDefault(), "%.2f GB", bytes / 1073741824.0);
        if (bytes >= 1048576L) return String.format(Locale.getDefault(), "%.1f MB", bytes / 1048576.0);
        if (bytes >= 1024L) return String.format(Locale.getDefault(), "%.1f KB", bytes / 1024.0);
        return bytes + " B";
    }
}
