package com.alalamy.phonemonitor;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

/** مركز تنظيف آمن: يحلل مساحة التخزين ويمسح ملفات الكاش الخاصة بالتطبيق فقط. */
class CleanerPage extends Page {
    private TextView cacheValue;
    private TextView storageValue;
    private TextView ramValue;
    private ProgressBar storageBar;
    private long scannedCacheBytes;

    CleanerPage(MainActivity activity) { super(activity); }

    @Override void show() {
        root.removeAllViews();
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(ui.title("مركز التنظيف الذكي"));
        root.addView(ui.label("تحليل مساحة الهاتف وتنظيف الملفات المؤقتة بأمان.", 12, Ui.MUTED, false),
                ui.spaced(0, 12));

        LinearLayout storage = ui.column();
        storage.setPadding(ui.dp(18), ui.dp(17), ui.dp(18), ui.dp(17));
        storage.setBackground(ui.rounded(Ui.CARD, 18));
        storage.addView(ui.label("مساحة التخزين الداخلية", 14, Ui.MUTED, true));
        storageValue = ui.label("جارٍ التحليل...", 21, Ui.INK, true);
        storage.addView(storageValue, ui.spaced(8, 10));
        storageBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        storageBar.setMax(100);
        storageBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.BLUE));
        storageBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.LINE));
        storage.addView(storageBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(9)));
        root.addView(storage, ui.spaced(0, 12));

        cacheValue = ui.card(root, "الملفات المؤقتة الخاصة بالعالمي",
                "جارٍ الفحص...", "يمكن حذف كاش هذا التطبيق فقط. لن يتم حذف صورك أو ملفاتك الشخصية أو بيانات التطبيقات الأخرى.");
        ramValue = ui.card(root, "ذاكرة RAM", "جارٍ القراءة...", 
                "أندرويد يدير ذاكرة التطبيقات تلقائياً؛ لا يمكن للتطبيق إغلاق تطبيقات أخرى بالقوة.");

        root.addView(ui.button("فحص الملفات المؤقتة", this::scan));
        root.addView(ui.button("تنظيف كاش تطبيق العالمي", Ui.RED, this::confirmClean));
        root.addView(ui.button("فتح إعدادات تخزين الهاتف", this::openStorageSettings));

        ui.card(root, "تنظيف متقدم", "إدارة ملفات التطبيقات الأخرى",
                "لأسباب أمنية، أندرويد لا يسمح للتطبيق بحذف كاش التطبيقات الأخرى مباشرة. يمكنك مراجعة خيارات التخزين من إعدادات الهاتف.");
        scan();
        refreshRam();
    }

    private void scan() {
        scannedCacheBytes = directorySize(activity.getCacheDir());
        File external = activity.getExternalCacheDir();
        if (external != null) scannedCacheBytes += directorySize(external);
        if (cacheValue != null) {
            cacheValue.setText(Ui.size(scannedCacheBytes) + " قابلة للمراجعة");
        }
        refreshStorage();
    }

    private void refreshStorage() {
        if (storageValue == null) return;
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            long total = fs.getTotalBytes();
            long free = fs.getAvailableBytes();
            long used = Math.max(0L, total - free);
            int percent = total > 0 ? (int) Math.min(100, used * 100L / total) : 0;
            storageValue.setText(Ui.size(used) + " مستخدم • " + Ui.size(free) + " متاح");
            storageBar.setProgress(percent);
        } catch (RuntimeException e) {
            storageValue.setText("تعذر قراءة مساحة التخزين");
        }
    }

    private void refreshRam() {
        if (ramValue == null) return;
        ActivityManager manager = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager == null) {
            ramValue.setText("غير متاح");
            return;
        }
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        manager.getMemoryInfo(info);
        long used = Math.max(0L, info.totalMem - info.availMem);
        int percent = info.totalMem > 0 ? (int) Math.min(100, used * 100L / info.totalMem) : 0;
        ramValue.setText(percent + "% مستخدم • " + Ui.size(info.availMem) + " متاح");
    }

    private void confirmClean() {
        scan();
        if (scannedCacheBytes <= 0) {
            Toast.makeText(activity, "لا توجد ملفات مؤقتة قابلة للحذف داخل تطبيق العالمي.", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle("تأكيد التنظيف")
                .setMessage("سيتم حذف " + Ui.size(scannedCacheBytes)
                        + " من ملفات الكاش الخاصة بتطبيق العالمي فقط. لن تُحذف بيانات التطبيقات الأخرى أو الصور أو المستندات. هل تريد المتابعة؟")
                .setPositiveButton("تنظيف الآن", (dialog, which) -> cleanOwnCache())
                .setNegativeButton("إلغاء", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void cleanOwnCache() {
        long before = scannedCacheBytes;
        boolean ok = deleteChildren(activity.getCacheDir());
        File external = activity.getExternalCacheDir();
        if (external != null) ok = deleteChildren(external) && ok;
        scan();
        Toast.makeText(activity, ok
                ? "اكتمل تنظيف كاش العالمي. المساحة التي كانت قابلة للتنظيف: " + Ui.size(before)
                : "تم التنظيف جزئياً؛ بعض الملفات ما زالت قيد الاستخدام.",
                Toast.LENGTH_LONG).show();
    }

    private static long directorySize(File file) {
        if (file == null || !file.exists()) return 0;
        if (file.isFile()) return file.length();
        File[] children = file.listFiles();
        if (children == null) return 0;
        long total = 0;
        for (File child : children) total += directorySize(child);
        return total;
    }

    private static boolean deleteChildren(File directory) {
        if (directory == null || !directory.exists()) return true;
        File[] children = directory.listFiles();
        if (children == null) return true;
        boolean success = true;
        for (File child : children) success = deleteRecursively(child) && success;
        return success;
    }

    private static boolean deleteRecursively(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteRecursively(child)) return false;
                }
            }
        }
        return !file.exists() || file.delete();
    }

    private void openStorageSettings() {
        try {
            Intent intent = new Intent(Build.VERSION.SDK_INT >= 26
                    ? Settings.ACTION_INTERNAL_STORAGE_SETTINGS : Settings.ACTION_SETTINGS);
            activity.startActivity(intent);
        } catch (Exception e) {
            activity.startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
