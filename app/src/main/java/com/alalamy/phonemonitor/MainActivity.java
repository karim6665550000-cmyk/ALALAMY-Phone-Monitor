package com.alalamy.phonemonitor;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout metrics;
    private TextView statusSummary;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTask = new Runnable() { public void run() { if (!isFinishing() && metrics != null) { refresh(); refreshHandler.postDelayed(this, 15000); } } };
    private final int bg = Color.rgb(7, 11, 19);
    private final int panel = Color.rgb(17, 25, 39);
    private final int panel2 = Color.rgb(22, 34, 52);
    private final int accent = Color.rgb(0, 190, 170);
    private final int blue = Color.rgb(54, 132, 245);
    private final int white = Color.rgb(241, 246, 253);
    private final int muted = Color.rgb(151, 166, 187);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(true);
        }
        buildScreen();
        refresh();
    }

    @Override public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle("تأكيد الخروج")
                .setMessage("هل تريد الخروج من تطبيق العالمي؟")
                .setPositiveButton("خروج", (dialog, which) -> finish())
                .setNegativeButton("إلغاء", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (metrics != null) refresh();
        refreshHandler.removeCallbacks(refreshTask);
        refreshHandler.postDelayed(refreshTask, 15000);
    }

    @Override protected void onPause() {
        refreshHandler.removeCallbacks(refreshTask);
        super.onPause();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bg);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setBackgroundColor(bg);
        scroll.addView(page);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(22), dp(28), dp(22), dp(42));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.rgb(0, 133, 245), Color.rgb(0, 105, 220)});
        heroBg.setCornerRadii(new float[]{0,0,0,0,dp(28),dp(28),dp(28),dp(28)});
        hero.setBackground(heroBg);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = label("فخرى العالمى", 24, Color.WHITE, true);
        brand.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView edition = label("ALALAMY PHONE CARE", 10, Color.WHITE, true);
        edition.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        header.addView(edition);
        hero.addView(header, matchWrap());

        TextView subtitle = label("منظف الهاتف والعناية الذكية", 14,
                Color.rgb(225, 241, 255), false);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subp = matchWrap();
        subp.topMargin = dp(8);
        hero.addView(subtitle, subp);

        LinearLayout.LayoutParams ringParams = new LinearLayout.LayoutParams(dp(224), dp(224));
        ringParams.topMargin = dp(26);
        TextView cleanCircle = label("ملفات غير مهمة\n\nينظف", 24, Color.WHITE, true);
        cleanCircle.setGravity(Gravity.CENTER);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.rgb(0, 126, 235));
        ring.setStroke(dp(7), Color.rgb(151, 220, 255));
        cleanCircle.setBackground(ring);
        cleanCircle.setElevation(dp(8));
        cleanCircle.setOnClickListener(v -> DiagnosticLaunch.show(MainActivity.this,
                "منظف الهاتف", () -> new CleanerPage(MainActivity.this).show()));
        hero.addView(cleanCircle, ringParams);
        page.addView(hero, matchWrap());

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(20), dp(16), dp(28));
        content.setBackgroundColor(bg);

        LinearLayout statusTile = new LinearLayout(this);
        statusTile.setOrientation(LinearLayout.HORIZONTAL);
        statusTile.setGravity(Gravity.CENTER_VERTICAL);
        statusTile.setPadding(dp(15), dp(13), dp(15), dp(13));
        statusTile.setBackground(rounded(panel, 20));

        PremiumIconView phoneIcon = new PremiumIconView(this, "phone", accent);
        phoneIcon.setPadding(dp(15), dp(15), dp(15), dp(15));
        GradientDrawable iconBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(28, 91, 126), Color.rgb(16, 43, 68)});
        iconBg.setCornerRadius(dp(18));
        iconBg.setStroke(dp(1), Color.rgb(39, 145, 167));
        phoneIcon.setBackground(iconBg);
        phoneIcon.setElevation(dp(3));
        statusTile.addView(phoneIcon, new LinearLayout.LayoutParams(dp(62), dp(62)));

        LinearLayout statusText = new LinearLayout(this);
        statusText.setOrientation(LinearLayout.VERTICAL);
        statusText.setPadding(dp(12), 0, 0, 0);
        TextView statusTitle = label("حالة الهاتف", 17, white, true);
        statusTitle.setGravity(Gravity.RIGHT);
        statusText.addView(statusTitle, matchWrap());
        statusSummary = label("جارٍ قراءة حالة الجهاز...", 12, accent, false);
        statusSummary.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams summaryParams = matchWrap();
        summaryParams.topMargin = dp(6);
        statusText.addView(statusSummary, summaryParams);
        statusTile.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(statusTile, matchWrap());

        metrics = new LinearLayout(this);
        metrics.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mp = matchWrap();
        mp.topMargin = dp(12);
        content.addView(metrics, mp);

        TextView toolsTitle = label("أدوات الهاتف", 19, white, true);
        toolsTitle.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams tp = matchWrap();
        tp.topMargin = dp(18);
        tp.bottomMargin = dp(12);
        content.addView(toolsTitle, tp);
        addToolGrid(content);

        Button refresh = new Button(this);
        refresh.setText("تحديث حالة الهاتف");
        refresh.setTextColor(Color.WHITE);
        refresh.setAllCaps(false);
        refresh.setTextSize(15);
        refresh.setBackground(rounded(accent, 18));
        refresh.setOnClickListener(v -> refresh());
        LinearLayout.LayoutParams rp = matchWrap();
        rp.topMargin = dp(12);
        content.addView(refresh, rp);

        TextView footer = label("ALALAMY PHONE CARE • فخرى العالمى", 11,
                muted, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = matchWrap();
        fp.topMargin = dp(18);
        content.addView(footer, fp);

        page.addView(content, matchWrap());
        setContentView(scroll);
    }

    private void addToolGrid(LinearLayout page) {
        addToolRow(page,
                "clean", "منظف الهاتف", "تنظيف آمن للتخزين", Color.rgb(0, 145, 235),
                () -> new CleanerPage(this).show(),
                "battery", "توفير البطارية", "إعدادات الطاقة", Color.rgb(245, 105, 45),
                () -> openSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS));
        addToolRow(page,
                "files", "إدارة الملفات", "استعراض ملفات الجهاز", Color.rgb(0, 170, 125),
                () -> openSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS, Settings.ACTION_SETTINGS),
                "apps", "إدارة التطبيقات", "التطبيقات والمساحة", Color.rgb(0, 185, 145),
                () -> openSettings(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS, Settings.ACTION_APPLICATION_SETTINGS));
        addToolRow(page,
                "tests", "اختبارات الهاتف", "الشاشة واللمس والكاميرا", Color.rgb(90, 105, 225),
                () -> new TestsPage(this).show(),
                "wifi", "مراقبة Wi-Fi", "الشبكة والأجهزة عبر الراوتر", Color.rgb(0, 150, 225),
                () -> new WifiMonitorPage(this).show());
        addToolRow(page,
                "ram", "مراقبة الذاكرة", "قراءة استهلاك RAM", Color.rgb(0, 175, 150),
                () -> new RamMonitorPage(this).show(),
                "report", "تقرير الهاتف", "مشاركة حالة الجهاز", Color.rgb(245, 155, 0),
                this::shareReport);
    }

    private void addToolRow(LinearLayout page,
                            String icon1, String title1, String detail1, int color1, Runnable action1,
                            String icon2, String title2, String detail2, int color2, Runnable action2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(toolCard(icon1, title1, detail1, color1, action1),
                new LinearLayout.LayoutParams(0, dp(132), 1));
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        row.addView(toolCard(icon2, title2, detail2, color2, action2),
                new LinearLayout.LayoutParams(0, dp(132), 1));
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(10);
        page.addView(row, params);
    }

    private View toolCard(String symbol, String title, String detail, int color, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(8), dp(12), dp(8), dp(10));
        card.setBackground(rounded(panel, 18));
        card.setElevation(dp(2));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> DiagnosticLaunch.show(MainActivity.this, title, action));

        LinearLayout iconTile = new LinearLayout(this);
        iconTile.setGravity(Gravity.CENTER);
        GradientDrawable iconSurface = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{blend(color, 0.24f), Color.rgb(20, 31, 48)});
        iconSurface.setCornerRadius(dp(17));
        iconSurface.setStroke(dp(1), blend(color, 0.62f));
        iconTile.setBackground(iconSurface);
        iconTile.setElevation(dp(3));
        PremiumIconView icon = new PremiumIconView(this, symbol, color);
        icon.setContentDescription("أيقونة " + title);
        iconTile.addView(icon, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(62), dp(58));
        card.addView(iconTile, iconParams);

        TextView name = label(title, 14, white, true);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        LinearLayout.LayoutParams nameParams = matchWrap();
        nameParams.topMargin = dp(7);
        card.addView(name, nameParams);

        TextView hint = label(detail, 10, muted, false);
        hint.setGravity(Gravity.CENTER);
        hint.setMaxLines(2);
        LinearLayout.LayoutParams hintParams = matchWrap();
        hintParams.topMargin = dp(3);
        card.addView(hint, hintParams);
        return card;
    }

    private void refresh() {
        if (metrics == null) return;
        metrics.removeAllViews();

        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int percent = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : -1;
        String batteryValue = percent >= 0 ? percent + "%" : "غير متاح";
        String batteryDetail = batteryState(battery);
        int temp = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        String temperature = temp >= 0 ? String.format(Locale.getDefault(), "%.1f °م", temp / 10.0) : "غير متاح";

        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (manager != null) manager.getMemoryInfo(memory);
        String ram = manager == null ? "غير متاح" :
                String.format(Locale.getDefault(), "%.1f / %.1f GB",
                        (memory.totalMem - memory.availMem) / 1073741824.0,
                        memory.totalMem / 1073741824.0);
        String ramDetail = manager == null ? "تعذر قراءة الذاكرة" :
                String.format(Locale.getDefault(), "متاح %.1f GB", memory.availMem / 1073741824.0);

        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes();
        long free = fs.getAvailableBytes();
        long used = Math.max(0, total - free);
        String storage = String.format(Locale.getDefault(), "%.1f GB مستخدم", used / 1073741824.0);
        String storageDetail = String.format(Locale.getDefault(), "%.1f GB متاح من %.1f GB",
                free / 1073741824.0, total / 1073741824.0);

        String connection = networkState();
        if (statusSummary != null) {
            statusSummary.setText("البطارية " + batteryValue + "  •  " + connection);
        }
        addMetricRow("البطارية", batteryValue, batteryDetail, "RAM", ram, ramDetail);
        addMetricRow("التخزين", storage, storageDetail, "حرارة البطارية", temperature, "قراءة حساس الجهاز");
        addMetricRow("الاتصال", connection, "حالة اتصال الإنترنت", "الجهاز",
                Build.MANUFACTURER + " " + Build.MODEL, "Android " + Build.VERSION.RELEASE);
    }

    private void addMetricRow(String t1, String v1, String d1, String t2, String v2, String d2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(metricCard(t1, v1, d1), new LinearLayout.LayoutParams(0, dp(126), 1));
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        row.addView(metricCard(t2, v2, d2), new LinearLayout.LayoutParams(0, dp(126), 1));
        LinearLayout.LayoutParams p = matchWrap();
        p.bottomMargin = dp(10);
        metrics.addView(row, p);
    }

    private View metricCard(String title, String value, String detail) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.RIGHT);
        card.setPadding(dp(13), dp(13), dp(13), dp(12));
        card.setBackground(rounded(panel, 18));
        TextView t = label(title, 12, muted, true);
        t.setGravity(Gravity.RIGHT);
        TextView v = label(value, 17, white, true);
        v.setGravity(Gravity.RIGHT);
        v.setMaxLines(2);
        v.setTextSize(value.length() > 19 ? 13 : 17);
        TextView d = label(detail, 10, accent, false);
        d.setGravity(Gravity.RIGHT);
        d.setMaxLines(2);
        card.addView(t);
        LinearLayout.LayoutParams vp = matchWrap();
        vp.topMargin = dp(8);
        card.addView(v, vp);
        LinearLayout.LayoutParams dp = matchWrap();
        dp.topMargin = dp(4);
        card.addView(d, dp);
        return card;
    }

    private void addAction(LinearLayout page, String title, String detail, String action,
                           int color, Runnable click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(13), dp(14), dp(13));
        row.setBackground(rounded(panel, 17));

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        TextView name = label(title, 15, white, true);
        name.setGravity(Gravity.RIGHT);
        TextView description = label(detail, 11, muted, false);
        description.setGravity(Gravity.RIGHT);
        text.addView(name);
        LinearLayout.LayoutParams desc = matchWrap();
        desc.topMargin = dp(4);
        text.addView(description, desc);
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));

        TextView button = label(action, 12, color, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(8), dp(12), dp(8));
        button.setBackground(rounded(panel2, 12));
        row.addView(button, new LinearLayout.LayoutParams(-2, -2));
        row.setOnClickListener(v -> click.run());
        button.setOnClickListener(v -> click.run());
        LinearLayout.LayoutParams p = matchWrap();
        p.bottomMargin = dp(9);
        page.addView(row, p);
    }

    private TextView sectionTitle(String text) {
        TextView title = label(text, 18, white, true);
        title.setGravity(Gravity.RIGHT);
        return title;
    }

    private void addTop(LinearLayout parent, View view) {
        LinearLayout.LayoutParams p = matchWrap();
        p.topMargin = dp(22);
        p.bottomMargin = dp(12);
        parent.addView(view, p);
    }

    private void openSettings(String primary, String fallback) {
        try {
            startActivity(new Intent(primary));
        } catch (Exception first) {
            try {
                startActivity(new Intent(fallback));
            } catch (Exception second) {
                Toast.makeText(this, "الإعداد غير متاح على هذا الجهاز", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void shareReport() {
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        String charge = level >= 0 && scale > 0 ? Math.round(level * 100f / scale) + "%" : "غير متاح";
        int temp = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        String temperature = temp >= 0 ? String.format(Locale.getDefault(), "%.1f °م", temp / 10.0) : "غير متاح";
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (manager != null) manager.getMemoryInfo(memory);
        String ram = manager != null ? String.format(Locale.getDefault(), "%.1f GB مستخدم من %.1f GB",
                (memory.totalMem - memory.availMem) / 1073741824.0, memory.totalMem / 1073741824.0) : "غير متاح";
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        String storage = String.format(Locale.getDefault(), "%.1f GB مستخدم / %.1f GB إجمالي",
                (fs.getTotalBytes() - fs.getAvailableBytes()) / 1073741824.0, fs.getTotalBytes() / 1073741824.0);
        String report = "تقرير حالة الهاتف - العالمي\n"
                + "الجهاز: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + "Android: " + Build.VERSION.RELEASE + "\n"
                + "البطارية: " + charge + " (" + batteryState(battery) + ")\n"
                + "حرارة البطارية: " + temperature + "\n"
                + "الذاكرة RAM: " + ram + "\n"
                + "التخزين: " + storage + "\n"
                + "الشبكة: " + networkState() + "\n\n"
                + "ملاحظة: التقرير قراءات لحظية ولا يمثل فحصًا لصحة البطارية أو ضمانًا لأداء الجهاز.\n"
                + "فخرى العالمى";
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "تقرير حالة الهاتف - العالمي");
        send.putExtra(Intent.EXTRA_TEXT, report);
        startActivity(Intent.createChooser(send, "مشاركة تقرير الهاتف"));
    }

    private String batteryState(Intent battery) {
        if (battery == null) return "حالة الشحن غير متاحة";
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (status == BatteryManager.BATTERY_STATUS_CHARGING) return "قيد الشحن";
        if (status == BatteryManager.BATTERY_STATUS_FULL) return "مشحونة بالكامل";
        if (status == BatteryManager.BATTERY_STATUS_DISCHARGING) return "تعمل على البطارية";
        if (status == BatteryManager.BATTERY_STATUS_NOT_CHARGING) return "موصولة لكن لا تشحن";
        return "حالة الشحن غير معروفة";
    }

    private String networkState() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return "غير متاح";
        Network network = cm.getActiveNetwork();
        if (network == null) return "غير متصل";
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            return "شبكة بدون إنترنت";
        if (Build.VERSION.SDK_INT >= 23 && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
            return "الشبكة متصلة والإنترنت غير مؤكد";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "بيانات الهاتف";
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
        return "متصل";
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return view;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int blend(int color, float amount) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        return Color.rgb((int)(r * amount), (int)(g * amount), (int)(b * amount));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }
}
