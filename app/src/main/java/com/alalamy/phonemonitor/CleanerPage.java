package com.alalamy.phonemonitor;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * يبحث عن الملفات المؤقتة وملفات التثبيت والملفات الكبيرة.
 * لا يحذف شيئاً إلا ما يحدده المستخدم ثم يؤكده.
 */
class CleanerPage extends Page {
    private static final long LARGE = 100L * 1024 * 1024;
    private static final int LIMIT = 300;

    private static class Found {
        File file;
        long size;
        String kind;
        boolean checked;
    }

    private List<Found> results;
    private boolean busy;

    CleanerPage(MainActivity activity) { super(activity); }

    @Override void show() {
        root.removeAllViews();
        root.addView(ui.title("تنظيف الهاتف"));
        if (!hasAccess()) {
            ui.card(root, "مطلوب إذن", "السماح بالوصول إلى الملفات",
                    "يحتاجه التطبيق للبحث عن الملفات غير الضرورية. لا يُحذف شيء بدون موافقتك.");
            root.addView(ui.button("منح الإذن", this::requestAccess));
        } else if (busy) {
            ui.card(root, "التنظيف", "جارٍ العمل...", "انتظر قليلاً");
        } else {
            root.addView(ui.button("فحص الملفات", this::scan));
            if (results != null) showResults();
        }
        root.addView(ui.title("كاش التطبيقات"));
        ui.card(root, "تنظيف من خلال النظام", "Android لا يسمح لتطبيق بحذف كاش غيره مباشرة",
                "الزر التالي يفتح أداة النظام المخصصة لذلك.");
        root.addView(ui.button("مسح الكاش / إدارة التخزين", this::systemCleaner));
    }

    private boolean hasAccess() {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return activity.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + activity.getPackageName())));
            } catch (Exception e) {
                open(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
            }
        } else {
            activity.requestPermissions(new String[] {Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    MainActivity.REQUEST_STORAGE);
        }
    }

    private boolean open(String action) {
        try {
            activity.startActivityForResult(new Intent(action), 2);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void systemCleaner() {
        if (Build.VERSION.SDK_INT >= 30 && hasAccess() && open(StorageManager.ACTION_CLEAR_APP_CACHE)) return;
        if (Build.VERSION.SDK_INT >= 25 && open(StorageManager.ACTION_MANAGE_STORAGE)) return;
        open(Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
    }

    private void scan() {
        busy = true;
        show();
        new Thread(() -> {
            List<Found> found = new ArrayList<>();
            walk(Environment.getExternalStorageDirectory(), 0, found);
            Collections.sort(found, (a, b) -> Long.compare(b.size, a.size));
            activity.runOnUiThread(() -> {
                busy = false;
                results = found.size() > LIMIT ? new ArrayList<>(found.subList(0, LIMIT)) : found;
                refreshIfVisible();
            });
        }).start();
    }

    private void refreshIfVisible() {
        if (root.getParent() != null) show();
    }

    private void walk(File folder, int depth, List<Found> found) {
        File[] files = folder.listFiles();
        if (files == null || depth > 12) return;
        for (File file : files) {
            if (isLink(file)) continue;
            if (file.isDirectory()) {
                if (depth == 0 && file.getName().equals("Android")) continue;
                walk(file, depth + 1, found);
                continue;
            }
            String name = file.getName().toLowerCase(Locale.ROOT);
            String parent = folder.getName().toLowerCase(Locale.ROOT);
            long size = file.length();
            String kind = null;
            boolean temporary = false;
            if (name.endsWith(".tmp") || name.endsWith(".temp") || parent.equals(".thumbnails")) {
                kind = "ملف مؤقت";
                temporary = true;
            } else if (name.endsWith(".log")) {
                kind = "ملف سجل";
            } else if (name.endsWith(".apk")) {
                kind = "ملف تثبيت APK";
            } else if (size >= LARGE) {
                kind = "ملف كبير";
            }
            if (kind == null) continue;
            Found item = new Found();
            item.file = file;
            item.size = size;
            item.kind = kind;
            item.checked = temporary;
            found.add(item);
        }
    }

    private static boolean isLink(File file) {
        try {
            File parent = file.getParentFile();
            File resolved = parent == null ? file : new File(parent.getCanonicalFile(), file.getName());
            return !resolved.getCanonicalFile().equals(resolved.getAbsoluteFile());
        } catch (IOException e) {
            return true;
        }
    }

    private void showResults() {
        if (results.isEmpty()) {
            ui.card(root, "النتيجة", "الهاتف نظيف", "لم يتم العثور على ملفات مطابقة");
            return;
        }
        TextView summary = ui.label("", 15, Ui.INK, true);
        root.addView(summary, ui.spaced(12, 8));
        View delete = ui.button("حذف المحدد", Ui.RED, this::confirm);
        root.addView(delete);
        root.addView(ui.label("الملفات المؤقتة فقط محددة مسبقاً. راجع أي ملف آخر قبل تحديده.",
                12, Ui.MUTED, false), ui.spaced(4, 8));
        String base = Environment.getExternalStorageDirectory().getAbsolutePath();
        for (Found item : results) {
            CheckBox box = new CheckBox(activity);
            box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            box.setTextColor(Ui.INK);
            box.setTextSize(13);
            box.setText(item.kind + " • " + Ui.size(item.size) + "\n"
                    + item.file.getAbsolutePath().replace(base + "/", ""));
            box.setChecked(item.checked);
            box.setOnCheckedChangeListener((button, checked) -> {
                item.checked = checked;
                summarize(summary);
            });
            root.addView(box, ui.spaced(0, 8));
        }
        summarize(summary);
    }

    private void summarize(TextView summary) {
        int count = 0;
        long size = 0;
        for (Found item : results) {
            if (!item.checked) continue;
            count++;
            size += item.size;
        }
        summary.setText("المحدد: " + count + " ملف • " + Ui.size(size));
    }

    private void confirm() {
        List<Found> selected = new ArrayList<>();
        long size = 0;
        for (Found item : results) {
            if (!item.checked) continue;
            selected.add(item);
            size += item.size;
        }
        if (selected.isEmpty()) {
            Toast.makeText(activity, "لم تحدد أي ملف", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(activity)
                .setTitle("تأكيد الحذف")
                .setMessage("سيتم حذف " + selected.size() + " ملف (" + Ui.size(size)
                        + ") نهائياً، ولا يمكن استرجاعها.")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", (dialog, which) -> delete(selected))
                .show();
    }

    private void delete(List<Found> selected) {
        busy = true;
        show();
        new Thread(() -> {
            List<Found> deleted = new ArrayList<>();
            long freed = 0;
            for (Found item : selected) {
                if (item.file.delete()) {
                    deleted.add(item);
                    freed += item.size;
                }
            }
            final long total = freed;
            activity.runOnUiThread(() -> {
                busy = false;
                results.removeAll(deleted);
                Toast.makeText(activity, "تم حذف " + deleted.size() + " من " + selected.size()
                        + " • " + Ui.size(total), Toast.LENGTH_LONG).show();
                refreshIfVisible();
            });
        }).start();
    }
}
