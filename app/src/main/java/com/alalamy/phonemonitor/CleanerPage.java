package com.alalamy.phonemonitor;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** مركز تنظيف آمن: يفحص ويحذف كاش التطبيق فقط، مع تنفيذ عمليات الملفات في الخلفية. */
class CleanerPage extends Page {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private TextView cacheValue;
    private TextView storageValue;
    private TextView ramValue;
    private TextView scanStatus;
    private ProgressBar storageBar;
    private android.widget.Button scanButton;
    private android.widget.Button cleanButton;
    private boolean visible;
    private boolean busy;
    private long scannedCacheBytes;

    CleanerPage(MainActivity activity) { super(activity); }

    @Override void show() {
        visible = true;
        root.removeAllViews();
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(ui.title("مركز التنظيف الذكي"));
        root.addView(ui.label("تحليل مساحة الهاتف وتنظيف الملفات المؤقتة بأمان.", 12, Ui.MUTED, false),
                ui.spaced(0, 12));

        LinearLayout storage = ui.column();
        storage.setPadding(ui.dp(18), ui.dp(17), ui.dp(18), ui.dp(17));
        storage.setBackground(ui.rounded(Ui.CARD, 18));
        storage.addView(ui.label("مساحة التخزين الداخلية", 14, Ui.MUTED, true));
        storageValue = ui.label("جارٍ قراءة المساحة...", 21, Ui.INK, true);
        storage.addView(storageValue, ui.spaced(8, 10));
        storageBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        storageBar.setMax(100);
        storageBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.BLUE));
        storageBar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.LINE));
        storage.addView(storageBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, ui.dp(9)));
        root.addView(storage, ui.spaced(0, 12));

        cacheValue = ui.card(root, "الملفات المؤقتة الخاصة بالعالمي",
                "بانتظار الفحص...", "يمكن حذف كاش هذا التطبيق فقط. لن يتم حذف صورك أو ملفاتك الشخصية أو بيانات التطبيقات الأخرى.");
        ramValue = ui.card(root, "ذاكرة RAM", "جارٍ القراءة...",
                "أندرويد يدير ذاكرة التطبيقات تلقائياً؛ لا يمكن للتطبيق إغلاق تطبيقات أخرى بالقوة.");

        scanButton = ui.button("فحص الملفات المؤقتة", this::scan);
        root.addView(scanButton);
        cleanButton = ui.button("تنظيف كاش تطبيق العالمي", Ui.RED, this::confirmClean);
        root.addView(cleanButton);
        scanStatus = ui.label("الفحص يتم في الخلفية حتى تظل الواجهة مستجيبة.", 11, Ui.MUTED, false);
        root.addView(scanStatus, ui.spaced(0, 8));
        setBusy(busy, busy ? "هناك عملية فحص أو تنظيف قيد التنفيذ..." : "الفحص يتم في الخلفية حتى تظل الواجهة مستجيبة.");
        root.addView(ui.button("فتح إعدادات تخزين الهاتف", this::openStorageSettings));

        ui.card(root, "تنظيف متقدم", "إدارة ملفات التطبيقات الأخرى",
                "لأسباب أمنية، أندرويد لا يسمح للتطبيق بحذف كاش التطبيقات الأخرى مباشرة. يمكنك مراجعة خيارات التخزين من إعدادات الهاتف.");
        refreshStorage();
        refreshRam();
        scan();
    }

    @Override void hide() {
        visible = false;
    }

    private void setBusy(boolean value, String message) {
        busy = value;
        if (scanButton != null) scanButton.setEnabled(!value);
        if (cleanButton != null) cleanButton.setEnabled(!value);
        if (scanStatus != null) scanStatus.setText(message);
    }

    private void scan() {
        if (busy || !visible) return;
        setBusy(true, "جارٍ فحص الملفات المؤقتة في الخلفية...");
        WORKER.execute(() -> {
            long bytes;
            try {
                bytes = directorySize(activity.getCacheDir());
                File external = activity.getExternalCacheDir();
                if (external != null) {
                    long extra = directorySize(external);
                    bytes = bytes < 0 || extra < 0 ? -1 : safeAdd(bytes, extra);
                }
            } catch (RuntimeException e) {
                bytes = -1;
            }
            final long result = bytes;
            mainHandler.post(() -> {
                if (!visible) {
                    setBusy(false, "اكتملت العملية أثناء وجودك في صفحة أخرى.");
                    return;
                }
                if (result < 0) {
                    setBusy(false, "تعذر قراءة بعض مجلدات الكاش؛ لم يتم اعتبارها فارغة.");
                    if (cacheValue != null) cacheValue.setText("تعذر إكمال الفحص");
                    return;
                }
                scannedCacheBytes = result;
                if (cacheValue != null) cacheValue.setText(Ui.size(result) + " قابلة للمراجعة");
                setBusy(false, result > 0 ? "اكتمل الفحص. راجع الحجم قبل التنظيف." : "لا توجد ملفات كاش قابلة للتنظيف حالياً.");
                refreshStorage();
            });
        });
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
        if (busy || !visible) return;
        setBusy(true, "جارٍ تحديث حجم الكاش قبل عرض التأكيد...");
        WORKER.execute(() -> {
            long bytes;
            try {
                bytes = directorySize(activity.getCacheDir());
                File external = activity.getExternalCacheDir();
                if (external != null) {
                    long extra = directorySize(external);
                    bytes = bytes < 0 || extra < 0 ? -1 : safeAdd(bytes, extra);
                }
            } catch (RuntimeException e) {
                bytes = -1;
            }
            final long measured = bytes;
            mainHandler.post(() -> {
                if (!visible) {
                    setBusy(false, "اكتملت العملية أثناء وجودك في صفحة أخرى.");
                    return;
                }
                if (measured < 0) {
                    setBusy(false, "تعذر قراءة الكاش بأمان؛ لم يتم بدء الحذف.");
                    if (cacheValue != null) cacheValue.setText("تعذر إكمال الفحص");
                    return;
                }
                scannedCacheBytes = measured;
                if (cacheValue != null) cacheValue.setText(Ui.size(measured) + " قابلة للمراجعة");
                setBusy(false, "تم تحديث الفحص.");
                if (measured <= 0) {
                    Toast.makeText(activity, "لا توجد ملفات مؤقتة قابلة للحذف داخل تطبيق العالمي.", Toast.LENGTH_LONG).show();
                    return;
                }
                new AlertDialog.Builder(activity)
                        .setTitle("تأكيد التنظيف")
                        .setMessage("سيتم حذف " + Ui.size(measured)
                                + " من ملفات الكاش الخاصة بتطبيق العالمي فقط. لن تُحذف بيانات التطبيقات الأخرى أو الصور أو المستندات. هل تريد المتابعة؟")
                        .setPositiveButton("تنظيف الآن", (dialog, which) -> cleanOwnCache())
                        .setNegativeButton("إلغاء", (dialog, which) -> dialog.dismiss())
                        .show();
            });
        });
    }

    private void cleanOwnCache() {
        if (busy || !visible) return;
        final long before = scannedCacheBytes;
        setBusy(true, "جارٍ تنظيف كاش التطبيق في الخلفية...");
        WORKER.execute(() -> {
            boolean ok;
            long remaining;
            try {
                ok = deleteChildren(activity.getCacheDir());
                File external = activity.getExternalCacheDir();
                if (external != null) ok = deleteChildren(external) && ok;
                remaining = directorySize(activity.getCacheDir());
                File extAfter = activity.getExternalCacheDir();
                if (extAfter != null) {
                    long extra = directorySize(extAfter);
                    remaining = remaining < 0 || extra < 0 ? -1 : safeAdd(remaining, extra);
                }
            } catch (RuntimeException e) {
                ok = false;
                remaining = -1;
            }
            final boolean success = ok && remaining == 0;
            final long left = remaining;
            mainHandler.post(() -> {
                if (!visible) {
                    setBusy(false, "اكتملت العملية أثناء وجودك في صفحة أخرى.");
                    return;
                }
                scannedCacheBytes = left;
                if (cacheValue != null) cacheValue.setText(left < 0 ? "تعذر قياس المتبقي" : Ui.size(left) + " متبقية");
                setBusy(false, success ? "اكتمل التنظيف." : "اكتمل التنظيف جزئياً أو تعذر التحقق من النتيجة.");
                refreshStorage();
                Toast.makeText(activity, success
                        ? "اكتمل تنظيف كاش العالمي. الحجم الذي فُحص قبل التنظيف: " + Ui.size(before)
                        : "تم التنظيف جزئياً؛ بعض الملفات ما زالت قيد الاستخدام.",
                        Toast.LENGTH_LONG).show();
            });
        });
    }

    private static long directorySize(File file) {
        try {
            if (file == null || !file.exists()) return 0;
            if (file.isFile()) return Math.max(0L, file.length());
            File[] children = file.listFiles();
            if (children == null) return -1;
            long total = 0;
            for (File child : children) {
                long size = directorySize(child);
                if (size < 0) return -1;
                total = safeAdd(total, size);
            }
            return total;
        } catch (SecurityException e) {
            return -1;
        }
    }

    private static long safeAdd(long first, long second) {
        return second > Long.MAX_VALUE - first ? Long.MAX_VALUE : first + second;
    }

    private static boolean deleteChildren(File directory) {
        try {
            if (directory == null || !directory.exists()) return true;
            File[] children = directory.listFiles();
            if (children == null) return false;
            boolean success = true;
            for (File child : children) success = deleteRecursively(child) && success;
            return success;
        } catch (SecurityException e) {
            return false;
        }
    }

    private static boolean deleteRecursively(File file) {
        try {
            if (file.isDirectory()) {
                File[] children = file.listFiles();
                if (children == null) return false;
                for (File child : children) {
                    if (!deleteRecursively(child)) return false;
                }
            }
            return !file.exists() || file.delete();
        } catch (SecurityException e) {
            return false;
        }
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
