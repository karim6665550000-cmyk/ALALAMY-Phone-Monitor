package com.alalamy.phonemonitor;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import java.util.Locale;

/** بطاقات حالة الجهاز: البطارية والذاكرة والتخزين. */
class StatusPage extends Page {
    StatusPage(MainActivity activity) { super(activity); }

    @Override void show() {
        root.removeAllViews();
        root.addView(ui.title("حالة الجهاز الآن"));
        Intent battery = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int percent = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : -1;
        String batteryLevel = percent >= 0 ? percent + "%" : "غير متاح";
        String batteryState = batteryState(battery);
        String batteryHealth = batteryHealth(battery);
        int temp = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        String temperature = temp >= 0 ? String.format(Locale.getDefault(), "%.1f °م", temp / 10.0) : "غير متاح";

        ActivityManager manager = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (manager != null) manager.getMemoryInfo(memory);
        String ram = manager == null ? "غير متاح" :
                String.format(Locale.getDefault(), "%.1f من %.1f GB مستخدم",
                        (memory.totalMem - memory.availMem) / 1073741824.0,
                        memory.totalMem / 1073741824.0);
        String ramState = manager == null ? "تعذر قراءة الذاكرة" :
                (memory.lowMemory ? "الذاكرة المتاحة منخفضة" : "الذاكرة المتاحة طبيعية");

        StatFs storageStats = new StatFs(Environment.getDataDirectory().getPath());
        long total = storageStats.getTotalBytes();
        long free = storageStats.getAvailableBytes();
        long used = Math.max(0, total - free);
        String storage = String.format(Locale.getDefault(), "%.1f GB مستخدم • %.1f GB متاح",
                used / 1073741824.0, free / 1073741824.0);
        String storageDetail = total > 0
                ? String.format(Locale.getDefault(), "إجمالي %.1f GB • الاستخدام %d%%",
                    total / 1073741824.0, Math.round(used * 100f / total))
                : "مساحة التخزين";

        ui.card(root, "البطارية", batteryLevel, batteryState + " • تقييم النظام: " + batteryHealth);
        ui.card(root, "حرارة البطارية", temperature, "قراءة حساس البطارية في الهاتف");
        ui.card(root, "الذاكرة العشوائية RAM", ram, ramState);
        ui.card(root, "مساحة التخزين", storage, storageDetail);
        ui.card(root, "الاتصال بالإنترنت", networkState(), "حالة اتصال الشبكة الحالية");
        ui.card(root, "معلومات الجهاز", Build.MANUFACTURER + " " + Build.MODEL,
                "Android " + Build.VERSION.RELEASE + " • API " + Build.VERSION.SDK_INT);
        root.addView(ui.button("تحديث البيانات", this::show));
    }

    private String batteryState(Intent battery) {
        if (battery == null) return "حالة الشحن غير متاحة";
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (status == BatteryManager.BATTERY_STATUS_CHARGING) return "قيد الشحن";
        if (status == BatteryManager.BATTERY_STATUS_FULL) return "مشحونة بالكامل";
        if (status == BatteryManager.BATTERY_STATUS_DISCHARGING) return "تعمل على البطارية";
        if (status == BatteryManager.BATTERY_STATUS_NOT_CHARGING) return "لا يتم الشحن حالياً";
        return "حالة الشحن غير معروفة";
    }

    private String batteryHealth(Intent battery) {
        if (battery == null) return "صحة البطارية غير متاحة";
        int health = battery.getIntExtra(BatteryManager.EXTRA_HEALTH, -1);
        switch (health) {
            case BatteryManager.BATTERY_HEALTH_GOOD: return "التقييم المعلن من النظام: جيد";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "تحذير النظام: حرارة البطارية مرتفعة";
            case BatteryManager.BATTERY_HEALTH_DEAD: return "تنبيه النظام: حالة البطارية حرجة";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "تنبيه النظام: جهد البطارية مرتفع";
            case BatteryManager.BATTERY_HEALTH_COLD: return "تنبيه النظام: درجة حرارة البطارية منخفضة";
            default: return "صحة البطارية غير محددة من النظام";
        }
    }

    private String networkState() {
        ConnectivityManager cm = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return "غير متاح";
        Network network = cm.getActiveNetwork();
        if (network == null) return "غير متصل";
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            return "لا يوجد اتصال بالإنترنت";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "متصل عبر Wi-Fi";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "متصل ببيانات الهاتف";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "متصل عبر Ethernet";
        return "متصل بالشبكة";
    }
}
