package com.alalamy.phonemonitor;

import android.app.Activity;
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
import android.os.Environment;
import android.os.StatFs;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout cards;
    private final int navy = Color.rgb(13, 27, 50);
    private final int blue = Color.rgb(27, 105, 210);
    private final int ink = Color.rgb(30, 42, 58);
    private final int muted = Color.rgb(105, 119, 138);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);
        buildScreen();
        refresh();
    }

    @Override protected void onResume() {
        super.onResume();
        if (cards != null) refresh();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(22), dp(20), dp(28));
        page.setBackgroundColor(Color.rgb(244, 247, 251));
        scroll.addView(page);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(22), dp(20), dp(22));
        header.setBackground(rounded(navy, 22));
        TextView brand = label("العالمي", 30, Color.WHITE, true);
        brand.setGravity(Gravity.RIGHT);
        TextView subtitle = label("مركز مراقبة حالة الهاتف", 14, Color.rgb(198, 215, 238), false);
        subtitle.setGravity(Gravity.RIGHT);
        header.addView(brand);
        header.addView(subtitle);
        page.addView(header, matchWrap());

        TextView section = label("حالة الجهاز الآن", 19, ink, true);
        section.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams sectionParams = matchWrap();
        sectionParams.topMargin = dp(24);
        sectionParams.bottomMargin = dp(12);
        page.addView(section, sectionParams);

        cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.VERTICAL);
        page.addView(cards, matchWrap());

        Button refresh = new Button(this);
        refresh.setText("تحديث البيانات");
        refresh.setTextColor(Color.WHITE);
        refresh.setAllCaps(false);
        refresh.setBackground(rounded(blue, 14));
        refresh.setOnClickListener(v -> refresh());
        LinearLayout.LayoutParams buttonParams = matchWrap();
        buttonParams.topMargin = dp(18);
        page.addView(refresh, buttonParams);

        Button diagnostics = new Button(this);
        diagnostics.setText("اختبارات مكونات الهاتف");
        diagnostics.setTextColor(Color.WHITE);
        diagnostics.setAllCaps(false);
        diagnostics.setBackground(rounded(navy, 14));
        diagnostics.setOnClickListener(v -> new TestsPage(this).show());
        LinearLayout.LayoutParams diagnosticsParams = matchWrap();
        diagnosticsParams.topMargin = dp(10);
        page.addView(diagnostics, diagnosticsParams);

        TextView footer = label("العالمي • إصدار 1.1.0", 12, muted, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = matchWrap();
        footerParams.topMargin = dp(20);
        page.addView(footer, footerParams);
        setContentView(scroll);
    }

    private void refresh() {
        if (cards == null) return;
        cards.removeAllViews();

        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? 100 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int percent = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : -1;
        String batteryLevel = percent >= 0 ? percent + "%" : "غير متاح";
        String batteryState = batteryState(battery);
        String batteryHealth = batteryHealth(battery);
        int temp = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1);
        String temperature = temp >= 0 ? String.format(Locale.getDefault(), "%.1f °م", temp / 10.0) : "غير متاح";

        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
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

        addCard("البطارية", batteryLevel, batteryState + " • " + batteryHealth);
        addCard("حرارة البطارية", temperature, "قراءة حساس البطارية في الهاتف");
        addCard("الذاكرة العشوائية RAM", ram, ramState);
        addCard("مساحة التخزين", storage, storageDetail);
        addCard("الاتصال بالإنترنت", networkState(), "حالة اتصال الشبكة الحالية");
        addCard("معلومات الجهاز", Build.MANUFACTURER + " " + Build.MODEL,
                "Android " + Build.VERSION.RELEASE + " • API " + Build.VERSION.SDK_INT);
    }

    private String batteryState(Intent battery) {
        if (battery == null) return "حالة الشحن غير متاحة";
        int status = battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        if (status == BatteryManager.BATTERY_STATUS_CHARGING) return "قيد الشحن";
        if (status == BatteryManager.BATTERY_STATUS_FULL) return "مشحونة بالكامل";
        if (status == BatteryManager.BATTERY_STATUS_DISCHARGING) return "تعمل على البطارية";
        if (status == BatteryManager.BATTERY_STATUS_NOT_CHARGING) return "غير موصولة بالشاحن";
        return "حالة الشحن غير معروفة";
    }

    private String batteryHealth(Intent battery) {
        if (battery == null) return "صحة البطارية غير متاحة";
        int health = battery.getIntExtra(BatteryManager.EXTRA_HEALTH, -1);
        switch (health) {
            case BatteryManager.BATTERY_HEALTH_GOOD: return "حالة البطارية: جيدة";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "تحذير: حرارة البطارية مرتفعة";
            case BatteryManager.BATTERY_HEALTH_DEAD: return "تنبيه: البطارية لا تعمل بشكل طبيعي";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "تنبيه: جهد البطارية مرتفع";
            case BatteryManager.BATTERY_HEALTH_COLD: return "تنبيه: درجة حرارة البطارية منخفضة";
            default: return "صحة البطارية غير محددة من النظام";
        }
    }

    private String networkState() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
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

    private void addCard(String title, String value, String detail) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(rounded(Color.WHITE, 18));
        TextView titleView = label(title, 14, muted, true);
        titleView.setGravity(Gravity.RIGHT);
        TextView valueView = label(value, 18, ink, true);
        valueView.setGravity(Gravity.RIGHT);
        TextView detailView = label(detail, 12, muted, false);
        detailView.setGravity(Gravity.RIGHT);
        card.addView(titleView);
        LinearLayout.LayoutParams valueParams = matchWrap();
        valueParams.topMargin = dp(4);
        card.addView(valueView, valueParams);
        LinearLayout.LayoutParams detailParams = matchWrap();
        detailParams.topMargin = dp(5);
        card.addView(detailView, detailParams);
        LinearLayout.LayoutParams cardParams = matchWrap();
        cardParams.bottomMargin = dp(11);
        cards.addView(card, cardParams);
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }
}
