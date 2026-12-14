package com.alalamy.phonemonitor;

import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** تشخيص محلي للهاتف مع تقرير يمكن مشاركته بإرادة المستخدم. */
class DiagnosticsPage extends Page {
    DiagnosticsPage(MainActivity activity) { super(activity); }

    @Override void show() {
        root.removeAllViews();
        root.addView(ui.title("تشخيص الهاتف"));
        root.addView(ui.label("قراءات من نظام Android — قد تختلف التفاصيل المتاحة حسب الشركة والطراز.",
                12, Ui.MUTED, false), ui.spaced(0, 12));

        Intent battery = activity.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) : -1;
        int temp = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        int voltage = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
        String batteryInfo = (pct < 0 ? "غير متاح" : pct + "%")
                + " • " + (temp < 0 ? "الحرارة غير متاحة" :
                String.format(Locale.getDefault(), "%.1f °م", temp / 10f));
        String powerInfo = (voltage < 0 ? "الجهد غير متاح" : voltage + " mV")
                + " • " + (battery == null ? "نوع البطارية غير متاح" :
                battery.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY));

        ui.card(root, "الشركة والطراز", Build.MANUFACTURER + " " + Build.MODEL,
                "اسم الجهاز: " + Build.DEVICE + " • اللوحة: " + Build.BOARD);
        ui.card(root, "النظام", "Android " + Build.VERSION.RELEASE,
                "مستوى API: " + Build.VERSION.SDK_INT + " • تصحيح الأمان: " + securityPatch());
        ui.card(root, "تطبيق العالمي", appVersion(),
                "معلومات إصدار التطبيق المثبت على الهاتف");
        ui.card(root, "المعالج", Runtime.getRuntime().availableProcessors() + " أنوية متاحة للتطبيق",
                "معمارية المعالج: " + join(Build.SUPPORTED_ABIS));
        ui.card(root, "الشاشة", displayInfo(),
                "معلومات مأخوذة من إعدادات الشاشة الحالية");
        ui.card(root, "البطارية", batteryInfo, powerInfo);
        ui.card(root, "التخزين الداخلي", storageInfo(),
                "المساحة المتاحة التي يعلنها نظام الملفات للتطبيق");
        ui.card(root, "المستشعرات", sensorInfo(),
                "عدد المستشعرات التي يتيحها النظام لهذا الهاتف");
        ui.card(root, "مدة تشغيل الهاتف", formatDuration(SystemClock.elapsedRealtime()),
                "الوقت منذ آخر تشغيل للنظام");

        root.addView(ui.button("مشاركة تقرير الهاتف", this::shareReport));
        root.addView(ui.label("ملاحظة: صحة البطارية الكيميائية وحرارة المعالج قد لا تكون متاحة عبر واجهات Android العامة.",
                11, Ui.MUTED, false), ui.spaced(12, 8));
    }

    private String appVersion() {
        try {
            android.content.pm.PackageInfo info =
                    activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            String version = info.versionName == null ? "غير محدد" : info.versionName;
            long code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
            return version + " (Build " + code + ")";
        } catch (Exception e) {
            return "غير متاح";
        }
    }

    private String securityPatch() {
        return Build.VERSION.SDK_INT >= 23 ? Build.VERSION.SECURITY_PATCH : "غير متاح";
    }

    private String displayInfo() {
        DisplayMetrics metrics = new DisplayMetrics();
        WindowManager wm = (WindowManager) activity.getSystemService(android.content.Context.WINDOW_SERVICE);
        if (wm == null) return "غير متاح";
        wm.getDefaultDisplay().getRealMetrics(metrics);
        return metrics.widthPixels + " × " + metrics.heightPixels + " • "
                + String.format(Locale.getDefault(), "%.0f dpi", metrics.densityDpi);
    }

    private String storageInfo() {
        try {
            StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
            return Ui.size(fs.getAvailableBytes()) + " متاح من " + Ui.size(fs.getTotalBytes());
        } catch (RuntimeException e) {
            return "غير متاح";
        }
    }

    private String sensorInfo() {
        SensorManager manager = (SensorManager) activity.getSystemService(android.content.Context.SENSOR_SERVICE);
        if (manager == null) return "غير متاح";
        List<Sensor> sensors = manager.getSensorList(Sensor.TYPE_ALL);
        return sensors.size() + " مستشعر";
    }

    private String join(String[] values) {
        if (values == null || values.length == 0) return "غير متاح";
        StringBuilder result = new StringBuilder();
        for (String value : values) {
            if (result.length() > 0) result.append(", ");
            result.append(value);
        }
        return result.toString();
    }

    private String formatDuration(long millis) {
        long seconds = millis / 1000;
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        return days + " يوم • " + hours + " ساعة • " + minutes + " دقيقة";
    }

    private String report() {
        StringBuilder text = new StringBuilder();
        text.append("تقرير هاتف - العالمي\n");
        text.append("تاريخ التقرير: ").append(DateFormat.getDateTimeInstance().format(new Date())).append("\n");
        text.append("الجهاز: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        text.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        text.append("تصحيح الأمان: ").append(securityPatch()).append("\n");
        text.append("إصدار تطبيق العالمي: ").append(appVersion()).append("\n");
        text.append("المعالج: ").append(join(Build.SUPPORTED_ABIS)).append("\n");
        text.append("عدد الأنوية المتاحة: ").append(Runtime.getRuntime().availableProcessors()).append("\n");
        text.append("الشاشة: ").append(displayInfo()).append("\n");
        text.append("التخزين: ").append(storageInfo()).append("\n");
        text.append("المستشعرات: ").append(sensorInfo()).append("\n");
        text.append("مدة التشغيل: ").append(formatDuration(SystemClock.elapsedRealtime())).append("\n");
        text.append("\nالبيانات محلية، وبعض القراءات تعتمد على ما يتيحه الجهاز.");
        return text.toString();
    }

    private void shareReport() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "تقرير هاتف - العالمي");
        send.putExtra(Intent.EXTRA_TEXT, report());
        activity.startActivity(Intent.createChooser(send, "مشاركة تقرير الهاتف"));
    }
}
