package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** أدوات تنظيف آمنة، مع تنفيذ عمليات الملفات خارج واجهة المستخدم. */
final class CleanerPage {
    private final Activity activity;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final int bg = Color.rgb(10, 18, 30);
    private final int white = Color.rgb(241, 246, 253);
    private final int muted = Color.rgb(151, 166, 187);
    private final int accent = Color.rgb(0, 210, 190);
    private TextView summary;
    private Button scanButton;
    private Button cleanButton;
    private AlertDialog dialog;
    private boolean closed;

    CleanerPage(Activity activity) { this.activity = activity; }

    void show() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(16), dp(18), dp(16));
        content.setBackgroundColor(bg);

        TextView intro = text("فحص آمن للمساحة والذاكرة", 19, white, true);
        content.addView(intro);

        TextView note = text("يعرض التطبيق مساحة التخزين والملفات المؤقتة الخاصة به فقط. لن نحذف صورك أو فيديوهاتك أو مستنداتك أو بيانات التطبيقات الأخرى.", 13, muted, false);
        LinearLayout.LayoutParams np = params();
        np.topMargin = dp(8);
        content.addView(note, np);

        summary = text("جارٍ تجهيز الفحص...", 14, accent, true);
        summary.setPadding(dp(14), dp(16), dp(14), dp(16));
        summary.setGravity(Gravity.RIGHT);
        summary.setBackground(panel());
        LinearLayout.LayoutParams sp = params();
        sp.topMargin = dp(16);
        content.addView(summary, sp);

        scanButton = addButton(content, "فحص الملفات المؤقتة", this::scanTemporaryFiles);
        cleanButton = addButton(content, "تنظيف الملفات المؤقتة الخاصة بالتطبيق", this::confirmClean);
        addButton(content, "تحليل مساحة الهاتف", () -> openSetting(Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        addButton(content, "إدارة التطبيقات", () -> openSetting(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        addButton(content, "إعدادات البطارية", () -> openSetting(Settings.ACTION_BATTERY_SAVER_SETTINGS));

        ActivityManager manager = (ActivityManager) activity.getSystemService(Activity.ACTIVITY_SERVICE);
        if (manager != null) {
            ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
            manager.getMemoryInfo(info);
            TextView ram = text(String.format(Locale.getDefault(),
                    "قراءة RAM عند فتح الشاشة: %.2f GB مستخدم • %.2f GB متاح من %.2f GB",
                    Math.max(0, info.totalMem - info.availMem) / 1073741824.0,
                    info.availMem / 1073741824.0, info.totalMem / 1073741824.0), 12, muted, false);
            LinearLayout.LayoutParams rp = params();
            rp.topMargin = dp(12);
            content.addView(ram, rp);
        }

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.addView(content);
        dialog = new AlertDialog.Builder(activity).setTitle("منظف الهاتف • العالمي")
                .setView(scroll).setNegativeButton("إغلاق", null).create();
        dialog.setOnDismissListener(d -> {
            closed = true;
            worker.shutdownNow();
        });
        dialog.show();
        scanTemporaryFiles();
    }

    private void scanTemporaryFiles() {
        if (closed || summary == null || worker.isShutdown()) return;
        setBusy(true, "جارٍ فحص الملفات المؤقتة ومساحة التخزين...");
        worker.execute(() -> {
            String result;
            try {
                long bytes = totalCacheBytes();
                StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
                long total = fs.getTotalBytes();
                long free = fs.getAvailableBytes();
                long used = Math.max(0, total - free);
                result = "اكتمل الفحص ✓\n"
                        + "التخزين المستخدم: " + format(used) + "\n"
                        + "المساحة المتاحة: " + format(free) + "\n"
                        + "إجمالي قسم البيانات: " + format(total) + "\n"
                        + "الملفات المؤقتة الخاصة بالتطبيق: " + format(bytes) + "\n\n"
                        + "ملاحظة: أندرويد لا يسمح للتطبيقات العادية بمسح ذاكرة التطبيقات الأخرى تلقائيًا.";
            } catch (Exception e) {
                result = "تعذر إكمال الفحص. حاول مرة أخرى.";
            }
            final String output = result;
            activity.runOnUiThread(() -> {
                if (isVisible()) {
                    summary.setText(output);
                    setBusy(false, null);
                }
            });
        });
    }

    private void confirmClean() {
        if (closed || worker.isShutdown()) return;
        new AlertDialog.Builder(activity)
                .setTitle("تأكيد التنظيف")
                .setMessage("سيتم حذف الملفات المؤقتة الخاصة بتطبيق العالمي فقط. لن يتم حذف الصور أو الفيديوهات أو المستندات أو بيانات التطبيقات الأخرى.")
                .setPositiveButton("تنظيف الآن", (d, w) -> clearOwnCache())
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void clearOwnCache() {
        if (closed || worker.isShutdown()) return;
        setBusy(true, "جارٍ تنظيف ذاكرة التطبيق المؤقتة...");
        worker.execute(() -> {
            long reclaimed = 0;
            boolean ok = true;
            try {
                long before = totalCacheBytes();
                ok &= deleteChildren(activity.getCacheDir());
                File[] external = activity.getExternalCacheDirs();
                if (external != null) {
                    for (File dir : external) if (dir != null) ok &= deleteChildren(dir);
                }
                reclaimed = Math.max(0, before - totalCacheBytes());
            } catch (Exception e) {
                ok = false;
            }
            final long saved = reclaimed;
            final boolean success = ok;
            activity.runOnUiThread(() -> {
                if (isVisible()) {
                    setBusy(false, null);
                    summary.setText(success
                            ? "اكتمل التنظيف ✓\nالمساحة المستردة تقريبًا: " + format(saved)
                                + "\nتم التعامل مع ذاكرة التطبيق المؤقتة فقط."
                            : "انتهى التنظيف مع بعض الملفات التي تعذر حذفها. أعد الفحص لمعرفة الحجم الحالي.");
                    Toast.makeText(activity, success ? "اكتمل تنظيف الملفات المؤقتة الخاصة بالتطبيق"
                            : "تعذر حذف بعض الملفات المؤقتة", Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private boolean isVisible() {
        return !closed && !activity.isFinishing() && !activity.isDestroyed()
                && dialog != null && dialog.isShowing();
    }

    private void setBusy(boolean busy, String message) {
        if (message != null) summary.setText(message);
        if (scanButton != null) scanButton.setEnabled(!busy);
        if (cleanButton != null) cleanButton.setEnabled(!busy);
        if (scanButton != null) scanButton.setAlpha(busy ? 0.55f : 1f);
        if (cleanButton != null) cleanButton.setAlpha(busy ? 0.55f : 1f);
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

    private boolean deleteChildren(File directory) {
        if (directory == null || !directory.exists()) return true;
        if (!directory.isDirectory()) return false;
        File[] children = directory.listFiles();
        if (children == null) return !directory.exists() || directory.list().length == 0;
        boolean success = true;
        for (File child : children) success &= deleteRecursively(child);
        return success;
    }

    private boolean deleteRecursively(File file) {
        if (file == null || !file.exists()) return true;
        boolean success = true;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children == null) return false;
            for (File child : children) success &= deleteRecursively(child);
        }
        try {
            if (file.exists() && !file.delete()) success = false;
        } catch (SecurityException ignored) {
            success = false;
        }
        return success;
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

    private Button addButton(LinearLayout parent, String title, Runnable action) {
        Button button = new Button(activity);
        button.setText(title);
        button.setTextColor(white);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.rgb(22, 34, 52));
        shape.setCornerRadius(dp(14));
        shape.setStroke(dp(1), Color.rgb(42, 62, 86));
        button.setBackground(shape);
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = params();
        p.topMargin = dp(9);
        parent.addView(button, p);
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.RIGHT);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private GradientDrawable panel() {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.rgb(22, 34, 52));
        d.setCornerRadius(dp(16));
        d.setStroke(dp(1), Color.rgb(37, 68, 89));
        return d;
    }

    private LinearLayout.LayoutParams params() {
        return new LinearLayout.LayoutParams(-1, -2);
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
