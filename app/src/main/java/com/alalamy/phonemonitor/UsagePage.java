package com.alalamy.phonemonitor;

import android.app.AppOpsManager;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;
import android.util.SparseArray;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** استهلاك بيانات الهاتف والواي فاي من سجل النظام. */
class UsagePage extends Page {
    private static final int APP_LIMIT = 15;
    private int period = 0;
    private int generation = 0;

    private static class AppUsage {
        String name;
        long mobile, wifi;
    }

    UsagePage(MainActivity activity) { super(activity); }

    @Override void show() {
        generation++;
        root.removeAllViews();
        root.addView(ui.title("استهلاك الإنترنت"));
        if (!hasAccess()) {
            ui.card(root, "مطلوب إذن خاص", "الوصول إلى بيانات الاستخدام",
                    "هذا الإذن يسمح بقراءة إحصاءات الشبكة التي يوفرها Android. لن يتم جمع بياناتك أو إرسالها إلى خادم.");
            root.addView(ui.button("فتح إعدادات الإذن", () -> {
                try {
                    activity.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                } catch (Exception ignored) { }
            }));
            return;
        }

        String[] names = {"اليوم", "آخر 7 أيام", "هذا الشهر"};
        for (int i = 0; i < names.length; i++) {
            final int index = i;
            root.addView(ui.button(names[i], i == period ? Ui.NAVY : Ui.BLUE, () -> {
                period = index;
                show();
            }));
        }
        TextView loading = ui.label("جارٍ حساب الاستهلاك...", 14, Ui.MUTED, false);
        root.addView(loading, ui.spaced(12, 12));

        final int request = ++generation;
        final long start = startOf(period);
        final long end = System.currentTimeMillis();
        Thread worker = new Thread(() -> {
            long mobile = -1;
            long wifi = -1;
            List<AppUsage> apps = new ArrayList<>();
            String error = null;
            try {
                NetworkStatsManager stats = (NetworkStatsManager)
                        activity.getSystemService(Context.NETWORK_STATS_SERVICE);
                if (stats == null) {
                    error = "خدمة إحصاءات الشبكة غير متاحة على هذا الجهاز";
                } else {
                    mobile = total(stats, ConnectivityManager.TYPE_MOBILE, start, end);
                    wifi = total(stats, ConnectivityManager.TYPE_WIFI, start, end);
                    apps = perApp(stats, start, end);
                }
            } catch (SecurityException e) {
                error = "Android لم يسمح بقراءة إحصاءات الشبكة. تحقق من الإذن.";
            } catch (RuntimeException e) {
                error = "تعذر قراءة بيانات الاستهلاك على هذا الإصدار من Android.";
            }

            final long resultMobile = mobile;
            final long resultWifi = wifi;
            final List<AppUsage> resultApps = apps;
            final String resultError = error;
            activity.runOnUiThread(() -> {
                if (request != generation || activity.isFinishing()) return;
                root.removeView(loading);
                if (resultError != null) {
                    ui.card(root, "تعذر إكمال الفحص", "حاول مرة أخرى", resultError);
                    root.addView(ui.button("إعادة المحاولة", this::show));
                    return;
                }
                ui.card(root, "بيانات الهاتف", format(resultMobile),
                        "إجمالي التنزيل والرفع خلال الفترة المحددة");
                ui.card(root, "شبكة Wi-Fi", format(resultWifi),
                        "إجمالي التنزيل والرفع خلال الفترة المحددة");
                root.addView(ui.title("أكثر التطبيقات استهلاكاً"));
                if (resultApps.isEmpty()) {
                    ui.card(root, "التطبيقات", "لا توجد بيانات ظاهرة",
                            "قد لا يعرض النظام إحصاءات لكل التطبيقات على هذا الهاتف.");
                }
                for (AppUsage app : resultApps) {
                    ui.card(root, app.name, Ui.size(app.mobile + app.wifi),
                            "بيانات الهاتف: " + Ui.size(app.mobile)
                                    + " • Wi-Fi: " + Ui.size(app.wifi));
                }
            });
        }, "AlAlamy-Network-Usage");
        worker.setDaemon(true);
        worker.start();
    }

    @Override void hide() {
        generation++;
    }

    private static String format(long bytes) {
        return bytes < 0 ? "غير متاح" : Ui.size(bytes);
    }

    private boolean hasAccess() {
        AppOpsManager ops = (AppOpsManager) activity.getSystemService(Context.APP_OPS_SERVICE);
        if (ops == null) return false;
        int mode = Build.VERSION.SDK_INT >= 29
                ? ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(), activity.getPackageName())
                : ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                        Process.myUid(), activity.getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }

    private static long startOf(int period) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        if (period == 1) calendar.add(Calendar.DAY_OF_MONTH, -6);
        if (period == 2) calendar.set(Calendar.DAY_OF_MONTH, 1);
        return calendar.getTimeInMillis();
    }

    private static long total(NetworkStatsManager stats, int type, long start, long end) {
        try {
            NetworkStats.Bucket bucket = stats.querySummaryForDevice(type, null, start, end);
            return bucket.getRxBytes() + bucket.getTxBytes();
        } catch (Exception e) {
            return -1;
        }
    }

    private List<AppUsage> perApp(NetworkStatsManager stats, long start, long end) {
        SparseArray<AppUsage> byUid = new SparseArray<>();
        collect(stats, ConnectivityManager.TYPE_MOBILE, start, end, byUid);
        collect(stats, ConnectivityManager.TYPE_WIFI, start, end, byUid);
        List<AppUsage> apps = new ArrayList<>();
        for (int i = 0; i < byUid.size(); i++) {
            AppUsage usage = byUid.valueAt(i);
            usage.name = appName(byUid.keyAt(i));
            apps.add(usage);
        }
        Collections.sort(apps, (a, b) ->
                Long.compare(b.mobile + b.wifi, a.mobile + a.wifi));
        return apps.size() > APP_LIMIT
                ? new ArrayList<>(apps.subList(0, APP_LIMIT)) : apps;
    }

    private static void collect(NetworkStatsManager stats, int type, long start, long end,
            SparseArray<AppUsage> byUid) {
        try (NetworkStats result = stats.querySummary(type, null, start, end)) {
            NetworkStats.Bucket bucket = new NetworkStats.Bucket();
            while (result.hasNextBucket()) {
                result.getNextBucket(bucket);
                AppUsage usage = byUid.get(bucket.getUid());
                if (usage == null) {
                    usage = new AppUsage();
                    byUid.put(bucket.getUid(), usage);
                }
                long bytes = bucket.getRxBytes() + bucket.getTxBytes();
                if (type == ConnectivityManager.TYPE_MOBILE) usage.mobile += bytes;
                else usage.wifi += bytes;
            }
        } catch (Exception ignored) {
            // بعض الأجهزة لا تعرض كل أنواع الإحصاءات.
        }
    }

    private String appName(int uid) {
        if (uid == NetworkStats.Bucket.UID_TETHERING) return "نقطة الاتصال (Hotspot)";
        if (uid == NetworkStats.Bucket.UID_REMOVED) return "تطبيقات محذوفة";
        if (uid == Process.SYSTEM_UID) return "نظام Android";
        PackageManager manager = activity.getPackageManager();
        String[] packages = manager.getPackagesForUid(uid);
        if (packages == null || packages.length == 0) return "خدمة نظام";
        try {
            return manager.getApplicationLabel(
                    manager.getApplicationInfo(packages[0], 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return packages[0];
        }
    }
}
